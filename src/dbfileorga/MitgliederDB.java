package dbfileorga;

import java.util.Iterator;
import java.util.NoSuchElementException;

public class MitgliederDB implements Iterable<Record>
{
	
	protected DBBlock db[] = new DBBlock[8];
	private boolean ordered = false;
	
	
	public MitgliederDB(boolean ordered){
		this();
		this.ordered = ordered;
		insertMitgliederIntoDB(ordered);
		
	}
	public MitgliederDB(){
		initDB();
	}
	
	private void initDB() {
		for (int i = 0; i<db.length; ++i){
			db[i]= new DBBlock();
		}
		
	}
	private void insertMitgliederIntoDB(boolean ordered) {
		MitgliederTableAsArray mitglieder = new MitgliederTableAsArray();
		String mitgliederDatasets[];
		if (ordered){
			mitgliederDatasets = mitglieder.recordsOrdered;
		}else{
			mitgliederDatasets = mitglieder.records;
		}
		for (String currRecord : mitgliederDatasets ){
			Record record = new Record(currRecord);
			if (ordered){
				insert(record);
			}else{
				appendRecord(record);
			}
		}	
	}

		
	protected int appendRecord(Record record){
		int currBlock = getBlockNumOfRecord(getNumberOfRecords());
		if (currBlock < 0){
			currBlock = 0;
		}
		for (int i = currBlock; i < db.length; ++i){
			int result = db[i].insertRecordAtTheEnd(record);
			if (result != -1){
				return result;
			}
		}
		return -1;
	}
	

	@Override
	public String toString(){
		String result = new String();
		for (int i = 0; i< db.length ; ++i){
			result += "Block "+i+"\n";
			result += db[i].toString();
			result += "-------------------------------------------------------------------------------------\n";
		}
		return result;
	}
	
	/**
	 * Returns the number of Records in the Database
	 * @return number of records stored in the database
	 */
	public int getNumberOfRecords(){
		int result = 0;
		for (DBBlock currBlock: db){
			result += currBlock.getNumberOfRecords();
		}
		return result;
	}
	
	/**
	 * Returns the block number of the given record number 
	 * @param recNum the record number to search for
	 * @return the block number or -1 if record is not found
	 */
	public int getBlockNumOfRecord(int recNum){
		int recCounter = 0;
		for (int i = 0; i< db.length; ++i){
			if (recNum <= (recCounter+db[i].getNumberOfRecords())){
				return i ;
			}else{
				recCounter += db[i].getNumberOfRecords();
			}
		}
		return -1;
	}
		
	public DBBlock getBlock(int i){
		return db[i];
	}
	
	
	/**
	 * Returns the record matching the record number
	 * @param recNum the term to search for
	 * @return the record matching the search term
	 */
	public Record read(int recNum){
		if (recNum <= 0 || recNum > getNumberOfRecords()){
			return null;
		}
		int blockNum = getBlockNumOfRecord(recNum);
		if (blockNum == -1){
			return null;
		}
		int prevRecords = 0;
		for (int i = 0; i < blockNum; ++i){
			prevRecords += db[i].getNumberOfRecords();
		}
		int recInBlock = recNum - prevRecords;
		return db[blockNum].getRecord(recInBlock);
	}
	
	/**
	 * Returns the number of the first record that matches the search term
	 * @param searchTerm the term to search for
	 * @return the number of the record in the DB -1 if not found
	 */
	public int findPos(String searchTerm){
		if (searchTerm == null){
			return -1;
		}
		int targetId = parseId(searchTerm);
		int recNum = 0;
		for (int i = 0; i < db.length; ++i){
			for (Record rec : db[i]){
				recNum++;
				String recIdStr = rec.getAttribute(1);
				if (searchTerm.equals(recIdStr)){
					return recNum;
				}
				if (ordered){
					int recId = parseId(recIdStr);
					if (recId != Integer.MIN_VALUE && targetId != Integer.MIN_VALUE && recId > targetId){
						return -1;
					}
				}
			}
		}
		return -1;
	}
	
	/**
	 * Inserts the record into the file and returns the record number
	 * @param record
	 * @return the record number of the inserted record
	 */
	public int insert(Record record){
		if (record == null){
			return -1;
		}
		if (!ordered){
			int recNum = getNumberOfRecords() + 1;
			int result = appendRecord(record);
			return (result == -1) ? -1 : recNum;
		}
		java.util.ArrayList<Record> records = toRecordList();
		records.add(record);
		records = sortRecordsById(records);
		int insertIdx = records.indexOf(record);
		rebuildFromList(records);
		return (insertIdx == -1) ? -1 : insertIdx + 1;
	}
	
	/**
	 * Deletes the record specified 
	 * @param numRecord number of the record to be deleted
	 */
	public void delete(int numRecord){
		if (numRecord <= 0 || numRecord > getNumberOfRecords()){
			return;
		}
		java.util.ArrayList<Record> records = toRecordList();
		records.remove(numRecord - 1);
		if (ordered){
			records = sortRecordsById(records);
		}
		rebuildFromList(records);
	}
	
	/**
	 * Replaces the record at the specified position with the given one.
	 * @param numRecord the position of the old record in the db
	 * @param record the new record
	 * 
	 */
	public void modify(int numRecord, Record record){
		if (record == null || numRecord <= 0 || numRecord > getNumberOfRecords()){
			return;
		}
		java.util.ArrayList<Record> records = toRecordList();
		records.remove(numRecord - 1);
		if (!ordered){
			records.add(numRecord - 1, record);
		}else{
			records.add(record);
			records = sortRecordsById(records);
		}
		rebuildFromList(records);
	}

	private java.util.ArrayList<Record> toRecordList(){
		java.util.ArrayList<Record> records = new java.util.ArrayList<>();
		for (int i = 0; i < db.length; ++i){
			for (Record rec : db[i]){
				records.add(rec);
			}
		}
		return records;
	}

	private void rebuildFromList(java.util.ArrayList<Record> records){
		for (int i = 0; i < db.length; ++i){
			db[i].delete();
		}
		for (Record rec : records){
			appendRecord(rec);
		}
	}

	private java.util.ArrayList<Record> sortRecordsById(java.util.ArrayList<Record> records){
		java.util.TreeMap<Integer, java.util.ArrayList<Record>> map = new java.util.TreeMap<>();
		java.util.ArrayList<Record> unknown = new java.util.ArrayList<>();
		for (Record record : records){
			int id = parseId(getIdStr(record));
			if (id == Integer.MIN_VALUE){
				unknown.add(record);
			}else{
				map.computeIfAbsent(id, k -> new java.util.ArrayList<>()).add(record);
			}
		}
		java.util.ArrayList<Record> result = new java.util.ArrayList<>(records.size());
		for (java.util.ArrayList<Record> bucket : map.values()){
			result.addAll(bucket);
		}
		result.addAll(unknown);
		return result;
	}

	private int parseId(String id){
		if (id == null){
			return Integer.MIN_VALUE;
		}
		try{
			return Integer.parseInt(id.trim());
		}catch (NumberFormatException e){
			return Integer.MIN_VALUE;
		}
	}

	private int compareIds(int a, String aStr, int b, String bStr){
		if (a != Integer.MIN_VALUE && b != Integer.MIN_VALUE){
			return Integer.compare(a, b);
		}
		if (aStr == null && bStr == null){
			return 0;
		}
		if (aStr == null){
			return -1;
		}
		if (bStr == null){
			return 1;
		}
		return aStr.compareTo(bStr);
	}

	private String getIdStr(Record record){
		if (record == null){
			return null;
		}
		String id = record.getAttribute(1);
		if (id != null){
			return id;
		}
		String s = record.toString();
		int idx = s.indexOf(Record.ATTDEL);
		if (idx > 0){
			return s.substring(0, idx);
		}
		return s;
	}

	
	@Override
	public Iterator<Record> iterator() {
		return new DBIterator();
	}
 
	private class DBIterator implements Iterator<Record> {

		    private int currBlock = 0;
		    private Iterator<Record> currBlockIter= db[currBlock].iterator();
	 
	        public boolean hasNext() {
	            if (currBlockIter.hasNext()){
	                return true; 
	            } else if (currBlock < (db.length-1)) { //continue search in the next block
	                return db[currBlock+1].iterator().hasNext();
	            }else{ 
	                return false;
	            }
	        }
	 
	        public Record next() {	        	
	        	if (currBlockIter.hasNext()){
	        		return currBlockIter.next();
	        	}else if (currBlock < db.length - 1){ //continue search in the next block
	        		currBlockIter= db[++currBlock].iterator();
	        		return currBlockIter.next();
	        	}else{
	        		throw new NoSuchElementException();
	        	}
	        }
	 
	        @Override
	        public void remove() {
	        	throw new UnsupportedOperationException();
	        }
	    } 
	 

}

package transaction;

/**
 * InvalidIndexException - 无效索引异常
 * 
 * 功能说明：
 * - 当查询使用的索引名称不存在时抛出此异常
 * - ResourceItem.getIndex() 方法会抛出此异常
 * 
 * @author DDB Project Team
 */
public class InvalidIndexException extends Exception
{
    /**
     * 构造函数
     * 
     * @param indexName 无效的索引名称
     */
    public InvalidIndexException(String indexName)
    {
        super("Invalid index: " + indexName);
    }
}


package transaction;

/**
 * InvalidTransactionException - 无效事务异常
 * 
 * 功能说明：
 * - 当传入的事务 ID 无效时抛出此异常
 * - 可能原因：
 *   1. 客户端提供了错误的 xid
 *   2. 事务已经提交或中止
 *   3. 事务从未存在过
 * 
 * @author DDB Project Team
 */
public class InvalidTransactionException extends Exception
{
    /**
     * 构造函数
     * 
     * @param Xid 无效的事务 ID
     * @param msg 详细信息
     */
    public InvalidTransactionException(int Xid, String msg)
    {
        super("The transaction " + Xid + " is invalid:" + msg);
    }
}


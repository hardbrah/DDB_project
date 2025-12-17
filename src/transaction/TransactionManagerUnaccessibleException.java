package transaction;

/**
 * TransactionManagerUnaccessibleException - 事务管理器不可访问异常
 * 
 * 功能说明：
 * - 当 RM 无法连接到 TM 时抛出此异常
 * - 可能原因：
 *   1. TM 进程崩溃
 *   2. 网络故障
 *   3. TM 尚未启动
 * 
 * @author DDB Project Team
 */
public class TransactionManagerUnaccessibleException extends Exception
{
    /**
     * 构造函数
     */
    public TransactionManagerUnaccessibleException()
    {
        super("Transaction Manager is inaccessible");
    }
}


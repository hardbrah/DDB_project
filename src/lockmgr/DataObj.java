package lockmgr;

/**
 * DataObj - 表示某数据项当前被哪些事务锁住
 * 
 * 功能说明：
 * - 继承 TrxnObj，以数据项维度组织锁信息
 * - 覆盖 hashCode() 和 key() 方法，使得相同数据项的锁请求
 *   可以在 TPHashTable 中聚集在同一个桶中
 * - 用于在 lockTable 中快速查找某数据项的所有占用情况
 * 
 * @author DDB Project Team
 */
public class DataObj extends TrxnObj
{
    // 继承的数据成员：
    // XObj:: protected int xid;
    // TrxnObj:: protected String strData;
    // TrxnObj:: protected int lockType;
    // TrxnObj:: public static final int READ = 0;
    // TrxnObj:: public static final int WRITE = 1;

    /**
     * 默认构造函数
     */
    DataObj()
    {
        super();
    }

    /**
     * 带参数的构造函数
     * 
     * @param xid 事务标识符
     * @param strData 数据项名称
     * @param lockType 锁类型（READ 或 WRITE）
     */
    DataObj(int xid, String strData, int lockType)
    {
        super(xid, strData, lockType);
    }

    /**
     * 计算哈希值
     * 使用数据项名称的哈希值，使得相同数据项落入同一个哈希桶
     * 
     * @return 数据项名称的哈希值
     */
    public int hashCode()
    {
        return strData.hashCode();
    }

    /**
     * 获取键值
     * 用于 TPHashTable.elements() 方法中按数据项名称聚合
     * 
     * @return 数据项名称的哈希值
     */
    public int key()
    {
        return strData.hashCode();
    }

    /**
     * 克隆对象
     * 
     * @return 新的 DataObj 实例
     */
    public Object clone()
    {
        DataObj d = new DataObj(this.xid, this.strData, this.lockType);
        return d;
    }
}


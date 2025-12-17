package lockmgr;

/**
 * TrxnObj - 表示事务在某数据项上的锁请求/持有锁
 * 
 * 功能说明：
 * - 继承 XObj，添加数据项名称和锁类型信息
 * - 用于在 lockTable 中以事务维度组织锁信息
 * - 支持 READ(共享锁) 和 WRITE(排他锁) 两种锁类型
 * 
 * @author DDB Project Team
 */
public class TrxnObj extends XObj
{
    /** 读锁类型 - 共享锁 */
    public static final int READ = 0;

    /** 写锁类型 - 排他锁 */
    public static final int WRITE = 1;

    /** 数据项名称 */
    protected String strData = null;

    /** 锁类型：READ 或 WRITE */
    protected int lockType = -1;

    // 继承的数据成员：
    // XObj::protected int xid = 0;

    /**
     * 默认构造函数
     */
    TrxnObj()
    {
        super();
        this.strData = null;
        this.lockType = -1;
    }

    /**
     * 带参数的构造函数
     * 
     * @param xid 事务标识符
     * @param strData 数据项名称
     * @param lockType 锁类型（READ 或 WRITE）
     */
    TrxnObj(int xid, String strData, int lockType)
    {
        super(xid);
        this.strData = new String(strData);

        if ((lockType == TrxnObj.READ) || (lockType == TrxnObj.WRITE))
        {
            this.lockType = lockType;
        }
        else
        {
            this.lockType = -1; // 无效的锁类型
        }
    }

    /**
     * 转换为字符串表示
     * 
     * @return 包含 xid、数据项名和锁类型的字符串
     */
    public String toString()
    {
        String outString = new String(super.toString() + "::strData(" + this.strData + ")::lockType(" + this.lockType
                + ")");
        return outString;
    }

    /**
     * 判断两个对象是否相等
     * 
     * @param t 待比较的对象
     * @return 如果 xid、数据项名和锁类型都相同，返回 true
     */
    public boolean equals(Object t)
    {
        if (t == null)
        {
            return false;
        }

        if (t instanceof TrxnObj)
        {
            if (this.xid == ((TrxnObj) t).getXId())
            {
                if (this.strData.equals(((TrxnObj) t).getDataName()))
                {
                    if (this.lockType == ((TrxnObj) t).getLockType())
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 克隆对象
     * 
     * @return 新的 TrxnObj 实例
     */
    public Object clone()
    {
        TrxnObj t = new TrxnObj(this.xid, this.strData, this.lockType);
        return t;
    }

    /**
     * 设置数据项名称
     * 
     * @param strData 新的数据项名称
     */
    public void setDataName(String strData)
    {
        this.strData = new String(strData);
    }

    /**
     * 获取数据项名称
     * 
     * @return 数据项名称的副本
     */
    public String getDataName()
    {
        String strData = new String(this.strData);
        return strData;
    }

    /**
     * 设置锁类型
     * 
     * @param lockType 新的锁类型（READ 或 WRITE）
     */
    public void setLockType(int lockType)
    {
        if ((lockType == TrxnObj.READ) || (lockType == TrxnObj.WRITE))
        {
            this.lockType = lockType;
        }
    }

    /**
     * 获取锁类型
     * 
     * @return 当前锁类型
     */
    public int getLockType()
    {
        return this.lockType;
    }
}


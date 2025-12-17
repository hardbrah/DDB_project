package lockmgr;

/**
 * XObj - 锁管理器哈希表元素的基类
 * 
 * 功能说明：
 * - 提供事务标识符 (xid) 的基本封装
 * - 实现基本的比较、哈希和克隆操作
 * - 作为 TrxnObj、DataObj、TimeObj 等的父类
 * 
 * @author DDB Project Team
 */
public class XObj
{
    /** 事务标识符，>0 表示有效的事务 ID */
    protected int xid = 0;

    /**
     * 默认构造函数
     * 将 xid 初始化为 0
     */
    XObj()
    {
        super();
        this.xid = 0;
    }

    /**
     * 带参数的构造函数
     * 
     * @param xid 事务标识符，必须 > 0 才会被设置
     */
    XObj(int xid)
    {
        super();

        if (xid > 0)
        {
            this.xid = xid;
        }
        else
        {
            this.xid = 0;
        }
    }

    /**
     * 转换为字符串表示
     * 
     * @return 格式为 "ClassName::xid(value)" 的字符串
     */
    public String toString()
    {
        String outString = new String(this.getClass() + "::xid(" + this.xid + ")");
        return outString;
    }

    /**
     * 获取事务标识符
     * 
     * @return 事务 ID
     */
    public int getXId()
    {
        return this.xid;
    }

    /**
     * 计算哈希值
     * 使用 xid 作为哈希值，用于 TPHashTable 中的索引计算
     * 
     * @return xid 的值
     */
    public int hashCode()
    {
        return this.xid;
    }

    /**
     * 判断两个对象是否相等
     * 
     * @param xobj 待比较的对象
     * @return 如果是 XObj 实例且 xid 相同，返回 true
     */
    public boolean equals(Object xobj)
    {
        if (xobj == null)
            return false;

        if (xobj instanceof XObj)
        {
            if (this.xid == ((XObj) xobj).getXId())
            {
                return true;
            }
        }
        return false;
    }

    /**
     * 克隆对象
     * 
     * @return 克隆后的对象，如果克隆失败返回 null
     */
    public Object clone()
    {
        try
        {
            XObj xobj = (XObj) super.clone();
            xobj.SetXId(this.xid);
            return xobj;
        }
        catch (CloneNotSupportedException clonenotsupported)
        {
            return null;
        }
    }

    /**
     * 获取键值
     * 用于 TPHashTable.elements() 方法中的分组查询
     * 
     * @return xid 作为键值
     */
    public int key()
    {
        return this.xid;
    }

    /**
     * 设置事务标识符（供克隆方法使用）
     * 
     * @param xid 新的事务 ID，必须 > 0 才会被设置
     */
    public void SetXId(int xid)
    {
        if (xid > 0)
        {
            this.xid = xid;
        }
        return;
    }
}


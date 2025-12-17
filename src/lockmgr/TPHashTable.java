package lockmgr;

import java.util.Vector;

/**
 * TPHashTable - 锁管理器专用的哈希表
 * 
 * 功能说明：
 * - 基于 Vector 实现的简化哈希表：Vector<Vector<XObj>>
 * - 每个桶是一个 Vector，存储哈希冲突的元素
 * - 支持按 key() 方法进行分组查询（elements 方法）
 * - 所有操作都是同步的，保证线程安全
 * 
 * 使用场景：
 * - lockTable：存储 TrxnObj 和 DataObj
 * - stampTable：存储 TimeObj
 * - waitTable：存储 WaitObj
 * 
 * @author DDB Project Team
 */
public class TPHashTable
{
    /** 每个哈希桶的初始容量 */
    private static final int HASH_DEPTH = 8;

    /** 哈希桶数组 */
    private Vector vect;

    /** 哈希表大小（桶的数量） */
    private int iSize;

    /**
     * 构造函数
     * 
     * @param iSize 哈希表大小（桶的数量）
     */
    TPHashTable(int iSize)
    {
        this.iSize = iSize;

        vect = new Vector(iSize);
        for (int i = 0; i < iSize; i++)
        {
            this.vect.addElement(new Vector(this.HASH_DEPTH));
        }
    }

    /**
     * 获取哈希表大小
     * 
     * @return 桶的数量
     */
    public int getSize()
    {
        return iSize;
    }

    /**
     * 添加元素到哈希表
     * 
     * @param xobj 待添加的元素
     */
    public synchronized void add(XObj xobj)
    {
        if (xobj == null)
            return;

        Vector vectSlot;

        // 计算哈希槽位
        int hashSlot = (xobj.hashCode() % this.iSize);
        if (hashSlot < 0)
        {
            hashSlot = -hashSlot;
        }
        vectSlot = (Vector) vect.elementAt(hashSlot);
        vectSlot.addElement(xobj);
    }

    /**
     * 查询哈希表中所有与指定对象的 key() 相同的元素
     * 
     * 功能说明：
     * - 首先根据 hashCode() 定位到哈希桶
     * - 然后在桶中查找所有 key() 相同的元素
     * - 用于查询某个事务的所有锁（TrxnObj）或某个数据项的所有锁（DataObj）
     * 
     * @param xobj 查询条件对象
     * @return 包含所有匹配元素的 Vector
     */
    public synchronized Vector elements(XObj xobj)
    {
        if (xobj == null)
            return (new Vector());

        Vector vectSlot; // 哈希桶
        Vector elemVect = new Vector(24); // 返回结果

        // 计算哈希槽位
        int hashSlot = (xobj.hashCode() % this.iSize);
        if (hashSlot < 0)
        {
            hashSlot = -hashSlot;
        }

        vectSlot = (Vector) vect.elementAt(hashSlot);

        // 在桶中查找所有 key() 相同的元素
        XObj xobj2;
        int size = vectSlot.size();
        for (int i = (size - 1); i >= 0; i--)
        {
            xobj2 = (XObj) vectSlot.elementAt(i);
            if (xobj.key() == xobj2.key())
            {
                elemVect.addElement(xobj2);
            }
        }
        return elemVect;
    }

    /**
     * 检查哈希表是否包含指定元素
     * 
     * @param xobj 待检查的元素
     * @return 如果包含返回 true，否则返回 false
     */
    public synchronized boolean contains(XObj xobj)
    {
        if (xobj == null)
            return false;

        Vector vectSlot;

        int hashSlot = (xobj.hashCode() % this.iSize);
        if (hashSlot < 0)
        {
            hashSlot = -hashSlot;
        }

        vectSlot = (Vector) vect.elementAt(hashSlot);
        return vectSlot.contains(xobj);
    }

    /**
     * 从哈希表中删除指定元素
     * 
     * @param xobj 待删除的元素
     * @return 如果成功删除返回 true，否则返回 false
     */
    public synchronized boolean remove(XObj xobj)
    {
        if (xobj == null)
            return false;

        Vector vectSlot;

        int hashSlot = (xobj.hashCode() % this.iSize);
        if (hashSlot < 0)
        {
            hashSlot = -hashSlot;
        }

        vectSlot = (Vector) vect.elementAt(hashSlot);
        return vectSlot.removeElement(xobj);
    }

    /**
     * 获取与指定对象 equals 的元素
     * 
     * @param xobj 查询条件对象
     * @return 匹配的元素，如果不存在返回 null
     */
    public synchronized XObj get(XObj xobj)
    {
        if (xobj == null)
            return null;

        Vector vectSlot;

        int hashSlot = (xobj.hashCode() % this.iSize);
        if (hashSlot < 0)
        {
            hashSlot = -hashSlot;
        }

        vectSlot = (Vector) vect.elementAt(hashSlot);

        XObj xobj2;
        int size = vectSlot.size();
        for (int i = 0; i < size; i++)
        {
            xobj2 = (XObj) vectSlot.elementAt(i);
            if (xobj.equals(xobj2))
            {
                return xobj2;
            }
        }
        return null;
    }

    /**
     * 获取哈希表中的所有元素
     * 
     * @return 包含所有元素的 Vector
     */
    public Vector allElements()
    {
        Vector vectSlot = null;
        XObj xobj = null;
        Vector hashContents = new Vector(1024);

        for (int i = 0; i < this.iSize; i++)
        {
            if ((this.vect).size() > 0)
            {
                vectSlot = (Vector) (this.vect).elementAt(i);

                for (int j = 0; j < vectSlot.size(); j++)
                {
                    xobj = (XObj) vectSlot.elementAt(j);
                    hashContents.addElement(xobj);
                }
            }
        }

        return hashContents;
    }

    /**
     * 删除所有与指定对象的 key() 相同的元素
     * 
     * @param xobj 查询条件对象
     */
    public synchronized void removeAll(XObj xobj)
    {
        if (xobj == null)
            return;

        Vector vectSlot;

        int hashSlot = (xobj.hashCode() % this.iSize);
        if (hashSlot < 0)
        {
            hashSlot = -hashSlot;
        }

        vectSlot = (Vector) vect.elementAt(hashSlot);

        XObj xobj2;
        int size = vectSlot.size();
        for (int i = (size - 1); i >= 0; i--)
        {
            xobj2 = (XObj) vectSlot.elementAt(i);
            if (xobj.key() == xobj2.key())
            {
                vectSlot.removeElementAt(i);
            }
        }
    }
}


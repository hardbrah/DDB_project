package lockmgr;

import java.util.BitSet;
import java.util.Vector;

/**
 * LockManager - 锁管理器（实现严格两阶段锁 Strict 2PL）
 * 
 * 功能说明：
 * - 提供阻塞式加锁/解锁机制
 * - 支持共享锁（READ）和排他锁（WRITE）
 * - 支持锁升级（READ → WRITE）
 * - 基于超时的死锁检测（默认 10 秒）
 * - 线程安全的锁表管理
 * 
 * 锁兼容矩阵：
 *          READ   WRITE
 *   READ    √      ×
 *   WRITE   ×      ×
 * 
 * 数据结构：
 * - lockTable：存储已授予的锁（TrxnObj 和 DataObj）
 * - stampTable：存储等待起始时间戳（TimeObj）
 * - waitTable：存储等待队列（WaitObj）
 * 
 * @author DDB Project Team
 */
public class LockManager
{
    /** 锁请求类型：读锁（共享锁） */
    public static final int READ = 0;

    /** 锁请求类型：写锁（排他锁） */
    public static final int WRITE = 1;

    /** 死锁超时时间：10 秒 */
    private static int DEADLOCK_TIMEOUT = 10000;

    /** 哈希表大小 */
    private static int TABLE_SIZE = 2039;

    /** 锁表：存储已授予的锁 */
    private static TPHashTable lockTable = new TPHashTable(TABLE_SIZE);

    /** 时间戳表：存储等待起始时间 */
    private static TPHashTable stampTable = new TPHashTable(TABLE_SIZE);

    /** 等待表：存储等待队列 */
    private static TPHashTable waitTable = new TPHashTable(TABLE_SIZE);

    /**
     * 构造函数
     * 每个 Resource Manager 需要构造一个 LockManager 实例
     */
    public LockManager()
    {
        super();
    }

    /**
     * 对数据项加锁（阻塞式）
     * 
     * 功能说明：
     * - 如果锁请求与现有锁冲突，线程将阻塞等待
     * - 支持锁升级：如果事务已持有 READ 锁，可以升级为 WRITE 锁
     * - 冗余请求（如已持有 READ 锁又请求 READ 锁）将被忽略
     * - 等待超过 DEADLOCK_TIMEOUT 将抛出 DeadlockException
     * 
     * @param xid 事务标识符，必须 >= 0
     * @param strData 数据项标识符，不能为 null
     * @param lockType 锁类型（READ 或 WRITE）
     * @return 如果参数无效返回 false，否则返回 true
     * @throws DeadlockException 如果检测到死锁（超时）
     */
    public boolean lock(int xid, String strData, int lockType) throws DeadlockException
    {
        // 参数校验
        if (xid < 0)
        {
            return false;
        }

        if (strData == null)
        {
            return false;
        }

        if ((lockType != TrxnObj.READ) && (lockType != TrxnObj.WRITE))
        {
            return false;
        }

        // 创建两个对象用于双向索引
        // TrxnObj: 按事务查询该事务持有的所有锁
        // DataObj: 按数据项查询该数据项被哪些事务占用
        TrxnObj trxnObj = new TrxnObj(xid, strData, lockType);
        DataObj dataObj = new DataObj(xid, strData, lockType);

        try
        {
            boolean bConflict = true;
            BitSet bConvert = new BitSet(1);

            // 循环尝试获取锁，直到成功或超时
            while (bConflict)
            {
                synchronized (this.lockTable)
                {
                    // 检查锁冲突
                    bConflict = lockConflict(dataObj, bConvert);
                    if (!bConflict)
                    {
                        // 无冲突，授予锁
                        synchronized (this.stampTable)
                        {
                            // 删除时间戳（如果存在）
                            TimeObj timeObj = new TimeObj(xid);
                            this.stampTable.remove(timeObj);
                        }
                        synchronized (this.waitTable)
                        {
                            // 从等待表中删除（如果存在）
                            WaitObj waitObj = new WaitObj(xid, strData, lockType);
                            this.waitTable.remove(waitObj);
                        }

                        if (bConvert.get(0) == true)
                        {
                            // 锁升级：READ → WRITE
                            System.out.println("[LockManager] Converting lock: xid=" + xid + ", data=" + strData);
                            convertLockTableObj(trxnObj);
                            convertLockTableObj(dataObj);
                        }
                        else
                        {
                            // 普通锁请求
                            this.lockTable.add(trxnObj);
                            this.lockTable.add(dataObj);
                        }
                    }
                }
                if (bConflict)
                {
                    // 存在冲突，进入等待
                    waitLock(dataObj);
                }
            }
        }
        catch (DeadlockException deadlock)
        {
            throw deadlock;
        }
        catch (RedundantLockRequestException redundantlockrequest)
        {
            // 冗余请求，直接忽略并返回成功
            return true;
        }

        return true;
    }

    /**
     * 释放事务持有的所有锁
     * 
     * 功能说明：
     * - 释放指定事务持有的所有锁
     * - 唤醒等待这些锁的其他事务
     * - READ 锁请求可以连续唤醒多个
     * - WRITE 锁请求只能唤醒一个，且必须是队首
     * 
     * @param xid 事务标识符，必须 >= 0
     * @return 如果参数无效返回 false，否则返回 true
     */
    public boolean unlockAll(int xid)
    {
        // 参数校验
        if (xid < 0)
        {
            return false;
        }

        TrxnObj trxnQueryObj = new TrxnObj(xid, "", -1);
        synchronized (this.lockTable)
        {
            // 获取该事务持有的所有锁
            Vector vect = this.lockTable.elements(trxnQueryObj);

            TrxnObj trxnObj;
            Vector waitVector;
            WaitObj waitObj;
            int size = vect.size();

            // 逆序遍历，逐个释放锁
            for (int i = (size - 1); i >= 0; i--)
            {
                trxnObj = (TrxnObj) vect.elementAt(i);
                this.lockTable.remove(trxnObj);

                DataObj dataObj = new DataObj(trxnObj.getXId(), trxnObj.getDataName(), trxnObj.getLockType());
                this.lockTable.remove(dataObj);

                // 检查是否有其他事务在等待该数据项
                synchronized (this.waitTable)
                {
                    // 获取等待该数据项的所有事务
                    waitVector = this.waitTable.elements(dataObj);
                    int waitSize = waitVector.size();
                    for (int j = 0; j < waitSize; j++)
                    {
                        waitObj = (WaitObj) waitVector.elementAt(j);
                        if (waitObj.getLockType() == LockManager.WRITE)
                        {
                            if (j == 0)
                            {
                                // WRITE 锁请求必须是队首才能被唤醒
                                // 获取该数据项当前的所有锁持有者
                                Vector vect1 = this.lockTable.elements(dataObj);

                                // 只有当没有其他事务持有锁时，才能唤醒 WRITE 请求
                                // 特殊情况：如果只剩下自己的一把锁（锁升级场景），也可以唤醒
                                if (vect1.size() == 0
                                        || (vect1.size() == 1 && ((XObj) vect1.elementAt(0)).getXId() == waitObj
                                                .getXId()))
                                {
                                    this.waitTable.remove(waitObj);

                                    try
                                    {
                                        synchronized (waitObj.getThread())
                                        {
                                            waitObj.getThread().notify();
                                        }
                                    }
                                    catch (Exception e)
                                    {
                                        System.out.println("[LockManager] Exception on unlock: " + e.getMessage());
                                    }
                                }
                                else
                                {
                                    // 还有其他事务持有锁，WRITE 请求无法授予
                                    break;
                                }
                            }

                            // 遇到 WRITE 请求，停止唤醒后续的 READ 请求
                            break;
                        }
                        else if (waitObj.getLockType() == LockManager.READ)
                        {
                            // READ 锁请求可以连续唤醒
                            this.waitTable.remove(waitObj);

                            try
                            {
                                synchronized (waitObj.getThread())
                                {
                                    waitObj.getThread().notify();
                                }
                            }
                            catch (Exception e)
                            {
                                System.out.println("[LockManager] Exception on unlock: " + e.getMessage());
                            }
                        }
                    }
                }
            }
        }

        return true;
    }

    /**
     * 检查锁冲突
     * 
     * @param dataObj 待检查的数据项锁请求
     * @param bitset 输出参数，如果是锁升级则设置 bitset[0] = true
     * @return 如果存在冲突返回 true，否则返回 false
     * @throws DeadlockException 如果检测到死锁
     * @throws RedundantLockRequestException 如果是冗余请求
     */
    private boolean lockConflict(DataObj dataObj, BitSet bitset) throws DeadlockException,
            RedundantLockRequestException
    {
        Vector vect = this.lockTable.elements(dataObj);
        DataObj dataObj2;
        int size = vect.size();

        // 遍历该数据项的所有锁持有者
        for (int i = 0; i < size; i++)
        {
            dataObj2 = (DataObj) vect.elementAt(i);
            if (dataObj.getXId() == dataObj2.getXId())
            {
                // 同一事务，检查是否是冗余请求或锁升级
                if (dataObj.getLockType() == DataObj.READ)
                {
                    // 已持有锁又请求 READ 锁 → 冗余
                    throw new RedundantLockRequestException(dataObj.getXId(), "Redundant READ lock request");
                }
                else if (dataObj.getLockType() == DataObj.WRITE)
                {
                    // 已持有锁又请求 WRITE 锁
                    if (dataObj2.getLockType() == DataObj.WRITE)
                    {
                        // 已持有 WRITE 锁 → 冗余
                        throw new RedundantLockRequestException(dataObj.getXId(), "Redundant WRITE lock request");
                    }
                    else
                    {
                        // 已持有 READ 锁，请求 WRITE 锁 → 锁升级
                        System.out.println("[LockManager] Lock upgrade request: xid=" + dataObj.getXId()
                                + ", data=" + dataObj.getDataName());
                        bitset.set(0);
                        // 继续检查是否有其他事务持有锁
                    }
                }
            }
            else
            {
                // 不同事务，检查锁兼容性
                if (dataObj.getLockType() == DataObj.READ)
                {
                    if (dataObj2.getLockType() == DataObj.WRITE)
                    {
                        // 请求 READ，但其他事务持有 WRITE → 冲突
                        return true;
                    }
                    // 请求 READ，其他事务持有 READ → 兼容
                }
                else if (dataObj.getLockType() == DataObj.WRITE)
                {
                    // 请求 WRITE，其他事务持有任何锁 → 冲突
                    return true;
                }
            }
        }

        // 无冲突
        return false;
    }

    /**
     * 等待锁（阻塞式）
     * 
     * @param dataObj 待获取的数据项锁
     * @throws DeadlockException 如果等待超时
     */
    private void waitLock(DataObj dataObj) throws DeadlockException
    {
        TimeObj timeObj = new TimeObj(dataObj.getXId());
        TimeObj timestamp = null;
        long timeBlocked = 0;
        Thread thisThread = Thread.currentThread();
        WaitObj waitObj = new WaitObj(dataObj.getXId(), dataObj.getDataName(), dataObj.getLockType(), thisThread);

        synchronized (this.stampTable)
        {
            Vector vect = this.stampTable.elements(timeObj);
            if (vect.size() == 0)
            {
                // 第一次等待，添加时间戳
                this.stampTable.add(timeObj);
                timestamp = timeObj;
            }
            else if (vect.size() == 1)
            {
                // 已经在等待，检查是否超时
                TimeObj prevStamp = (TimeObj) vect.firstElement();
                timestamp = prevStamp;
                timeBlocked = timeObj.getTime() - prevStamp.getTime();
                if (timeBlocked >= LockManager.DEADLOCK_TIMEOUT)
                {
                    // 超时，认为发生死锁
                    cleanupDeadlock(prevStamp, waitObj);
                }
            }
        }

        // 将等待请求加入等待表
        synchronized (this.waitTable)
        {
            if (!this.waitTable.contains(waitObj))
            {
                this.waitTable.add(waitObj);
            }
        }

        // 阻塞等待
        synchronized (thisThread)
        {
            try
            {
                thisThread.wait(LockManager.DEADLOCK_TIMEOUT - timeBlocked);
                TimeObj currTime = new TimeObj(dataObj.getXId());
                timeBlocked = currTime.getTime() - timestamp.getTime();
                if (timeBlocked >= LockManager.DEADLOCK_TIMEOUT)
                {
                    // 等待超时
                    cleanupDeadlock(timestamp, waitObj);
                }
                else
                {
                    return;
                }
            }
            catch (InterruptedException e)
            {
                System.out.println("[LockManager] Thread interrupted: " + e.getMessage());
            }
        }
    }

    /**
     * 清理死锁状态并抛出异常
     * 
     * @param tmObj 时间戳对象
     * @param waitObj 等待对象
     * @throws DeadlockException 死锁异常
     */
    private void cleanupDeadlock(TimeObj tmObj, WaitObj waitObj) throws DeadlockException
    {
        synchronized (this.stampTable)
        {
            synchronized (this.waitTable)
            {
                this.stampTable.remove(tmObj);
                this.waitTable.remove(waitObj);
            }
        }
        throw new DeadlockException(waitObj.getXId(), "Sleep timeout...deadlock.");
    }

    /**
     * 执行锁升级（READ → WRITE）
     * 
     * @param trxnObj 事务锁对象
     */
    private void convertLockTableObj(TrxnObj trxnObj)
    {
        // 将锁类型临时设为 READ 以便查找
        trxnObj.setLockType(TrxnObj.READ);
        TrxnObj trxnObj2 = (TrxnObj) this.lockTable.get(trxnObj);
        // 更新为 WRITE 锁
        trxnObj2.setLockType(TrxnObj.WRITE);
    }
}


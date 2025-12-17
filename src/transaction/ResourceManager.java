package transaction;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Collection;
import java.util.Set;

import lockmgr.DeadlockException;

/**
 * ResourceManager - 资源管理器接口
 * 
 * 功能说明：
 * - 管理特定类型的资源（航班/酒店/租车/客户）
 * - 提供数据的 CRUD 操作
 * - 实现 2PC 协议的参与者角色
 * - 支持故障注入用于测试
 * 
 * @author DDB Project Team
 */
public interface ResourceManager extends Remote
{
    /**
     * 获取当前活跃的事务集合
     * 
     * @return 事务 ID 集合
     * @throws RemoteException RMI 异常
     */
    public Set getTransactions() throws RemoteException;

    /**
     * 设置故障注入时机
     * 
     * @param time 故障时机（AfterEnlist/BeforePrepare/AfterPrepare/BeforeCommit/BeforeAbort）
     * @throws RemoteException RMI 异常
     */
    public void setDieTime(String time) throws RemoteException;

    /**
     * 重新连接到 TM
     * 
     * @return 如果成功返回 true
     * @throws RemoteException RMI 异常
     */
    public boolean reconnect() throws RemoteException;

    /**
     * 立即终止（故障注入）
     * 
     * @return 如果成功返回 true（实际上不会返回）
     * @throws RemoteException RMI 异常
     */
    public boolean dieNow() throws RemoteException;

    /**
     * 心跳检测
     * 
     * @throws RemoteException RMI 异常
     */
    public void ping() throws RemoteException;

    /**
     * 获取 RM 标识符
     * 
     * @return RM 名称
     * @throws RemoteException RMI 异常
     */
    public String getID() throws RemoteException;

    /**
     * 查询表中的所有数据项
     * 
     * @param xid 事务 ID
     * @param tablename 表名
     * @return 数据项集合
     * @throws DeadlockException 如果检测到死锁
     * @throws InvalidTransactionException 如果事务无效
     * @throws RemoteException RMI 异常
     */
    public Collection query(int xid, String tablename) throws DeadlockException, InvalidTransactionException,
            RemoteException;

    /**
     * 按主键查询数据项
     * 
     * @param xid 事务 ID
     * @param tablename 表名
     * @param key 主键
     * @return 数据项，如果不存在返回 null
     * @throws DeadlockException 如果检测到死锁
     * @throws InvalidTransactionException 如果事务无效
     * @throws RemoteException RMI 异常
     */
    public ResourceItem query(int xid, String tablename, Object key) throws DeadlockException,
            InvalidTransactionException, RemoteException;

    /**
     * 按索引查询数据项
     * 
     * @param xid 事务 ID
     * @param tablename 表名
     * @param indexName 索引名称
     * @param indexVal 索引值
     * @return 数据项集合
     * @throws DeadlockException 如果检测到死锁
     * @throws InvalidTransactionException 如果事务无效
     * @throws InvalidIndexException 如果索引不存在
     * @throws RemoteException RMI 异常
     */
    public Collection query(int xid, String tablename, String indexName, Object indexVal) throws DeadlockException,
            InvalidTransactionException, InvalidIndexException, RemoteException;

    /**
     * 更新数据项
     * 
     * @param xid 事务 ID
     * @param tablename 表名
     * @param key 主键
     * @param newItem 新数据项
     * @return 如果成功返回 true
     * @throws DeadlockException 如果检测到死锁
     * @throws InvalidTransactionException 如果事务无效
     * @throws RemoteException RMI 异常
     */
    public boolean update(int xid, String tablename, Object key, ResourceItem newItem) throws DeadlockException,
            InvalidTransactionException, RemoteException;

    /**
     * 插入数据项
     * 
     * @param xid 事务 ID
     * @param tablename 表名
     * @param newItem 新数据项
     * @return 如果成功返回 true
     * @throws DeadlockException 如果检测到死锁
     * @throws InvalidTransactionException 如果事务无效
     * @throws RemoteException RMI 异常
     */
    public boolean insert(int xid, String tablename, ResourceItem newItem) throws DeadlockException,
            InvalidTransactionException, RemoteException;

    /**
     * 删除数据项
     * 
     * @param xid 事务 ID
     * @param tablename 表名
     * @param key 主键
     * @return 如果成功返回 true
     * @throws DeadlockException 如果检测到死锁
     * @throws InvalidTransactionException 如果事务无效
     * @throws RemoteException RMI 异常
     */
    public boolean delete(int xid, String tablename, Object key) throws DeadlockException,
            InvalidTransactionException, RemoteException;

    /**
     * 按索引批量删除数据项
     * 
     * @param xid 事务 ID
     * @param tablename 表名
     * @param indexName 索引名称
     * @param indexVal 索引值
     * @return 删除的数据项数量
     * @throws DeadlockException 如果检测到死锁
     * @throws InvalidTransactionException 如果事务无效
     * @throws InvalidIndexException 如果索引不存在
     * @throws RemoteException RMI 异常
     */
    public int delete(int xid, String tablename, String indexName, Object indexVal) throws DeadlockException,
            InvalidTransactionException, InvalidIndexException, RemoteException;

    /**
     * 准备提交（2PC 第一阶段）
     * 
     * @param xid 事务 ID
     * @return 如果可以提交返回 true
     * @throws InvalidTransactionException 如果事务无效
     * @throws RemoteException RMI 异常
     */
    public boolean prepare(int xid) throws InvalidTransactionException, RemoteException;

    /**
     * 提交事务（2PC 第二阶段）
     * 
     * @param xid 事务 ID
     * @throws InvalidTransactionException 如果事务无效
     * @throws RemoteException RMI 异常
     */
    public void commit(int xid) throws InvalidTransactionException, RemoteException;

    /**
     * 中止事务
     * 
     * @param xid 事务 ID
     * @throws InvalidTransactionException 如果事务无效
     * @throws RemoteException RMI 异常
     */
    public void abort(int xid) throws InvalidTransactionException, RemoteException;

    /** RM 的 RMI 名称 */
    public static final String RMINameFlights = "RMFlights";
    public static final String RMINameRooms = "RMRooms";
    public static final String RMINameCars = "RMCars";
    public static final String RMINameCustomers = "RMCustomers";
}


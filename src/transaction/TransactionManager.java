package transaction;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * TransactionManager - 事务管理器接口
 * 
 * 功能说明：
 * - 管理分布式事务的生命周期
 * - 实现 2PC 协议的协调者角色
 * - 维护事务与 RM 的映射关系
 * - 处理事务的提交和中止
 * 
 * @author DDB Project Team
 */
public interface TransactionManager extends Remote
{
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
     * RM 加入事务（Enlist）
     * 
     * 功能说明：
     * - 当 RM 首次参与某个事务时调用
     * - TM 记录该 RM 参与了该事务
     * - 用于 2PC 协议的准备阶段
     * 
     * @param xid 事务 ID
     * @param rm RM 引用
     * @throws RemoteException RMI 异常
     */
    public void enlist(int xid, ResourceManager rm) throws RemoteException;

    /**
     * 提交事务（2PC 协调者）
     * 
     * 功能说明：
     * - 第一阶段：向所有参与的 RM 发送 prepare 请求
     * - 如果所有 RM 都返回 true，进入第二阶段
     * - 第二阶段：向所有 RM 发送 commit 请求
     * - 如果任何 RM 返回 false 或超时，向所有 RM 发送 abort 请求
     * 
     * @param xid 事务 ID
     * @return 如果提交成功返回 true
     * @throws RemoteException RMI 异常
     * @throws InvalidTransactionException 如果事务无效
     * @throws TransactionAbortedException 如果事务被中止
     */
    public boolean commit(int xid) throws RemoteException, InvalidTransactionException, TransactionAbortedException;

    /**
     * 中止事务
     * 
     * @param xid 事务 ID
     * @throws RemoteException RMI 异常
     * @throws InvalidTransactionException 如果事务无效
     */
    public void abort(int xid) throws RemoteException, InvalidTransactionException;

    /** TM 的 RMI 名称 */
    public static final String RMIName = "TM";
}


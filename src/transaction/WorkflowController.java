package transaction;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 * WorkflowController - 工作流控制器接口（系统对外统一入口）
 * 
 * 功能说明：
 * - 提供完整的业务 API（事务管理、资源管理、查询、预订）
 * - 协调 TM 和各个 RM 的操作
 * - 隐藏分布式系统的复杂性
 * 
 * @author DDB Project Team
 */
public interface WorkflowController extends Remote
{
    // ========== 事务管理 ==========
    
    /**
     * 开始新事务
     * 
     * @return 事务 ID (> 0)，如果失败返回 <= 0
     * @throws RemoteException RMI 异常
     */
    public int start() throws RemoteException;
    
    /**
     * 提交事务
     * 
     * @param xid 事务 ID
     * @return 如果成功返回 true
     * @throws RemoteException RMI 异常
     * @throws TransactionAbortedException 如果事务被中止
     * @throws InvalidTransactionException 如果事务无效
     */
    public boolean commit(int xid) throws RemoteException, TransactionAbortedException, InvalidTransactionException;
    
    /**
     * 中止事务
     * 
     * @param xid 事务 ID
     * @throws RemoteException RMI 异常
     * @throws InvalidTransactionException 如果事务无效
     */
    public void abort(int xid) throws RemoteException, InvalidTransactionException;

    // ========== 航班管理 ==========
    
    public boolean addFlight(int xid, String flightNum, int numSeats, int price) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public boolean deleteFlight(int xid, String flightNum) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public int queryFlight(int xid, String flightNum) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public int queryFlightPrice(int xid, String flightNum) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public boolean reserveFlight(int xid, String custName, String flightNum) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;

    // ========== 酒店管理 ==========
    
    public boolean addRooms(int xid, String location, int numRooms, int price) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public boolean deleteRooms(int xid, String location, int numRooms) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public int queryRooms(int xid, String location) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public int queryRoomsPrice(int xid, String location) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public boolean reserveRoom(int xid, String custName, String location) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;

    // ========== 租车管理 ==========
    
    public boolean addCars(int xid, String location, int numCars, int price) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public boolean deleteCars(int xid, String location, int numCars) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public int queryCars(int xid, String location) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public int queryCarsPrice(int xid, String location) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public boolean reserveCar(int xid, String custName, String location) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;

    // ========== 客户管理 ==========
    
    public boolean newCustomer(int xid, String custName) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public boolean deleteCustomer(int xid, String custName) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;
        
    public int queryCustomerBill(int xid, String custName) 
        throws RemoteException, TransactionAbortedException, InvalidTransactionException;

    // ========== 系统管理 ==========
    
    /**
     * 重新连接到所有组件
     * 
     * @return 如果成功返回 true
     * @throws RemoteException RMI 异常
     */
    public boolean reconnect() throws RemoteException;
    
    /**
     * 终止指定组件
     * 
     * @param who 组件名称（TM/RMFlights/RMRooms/RMCars/RMCustomers/WC/ALL）
     * @return 如果成功返回 true
     * @throws RemoteException RMI 异常
     */
    public boolean dieNow(String who) throws RemoteException;

    /** WC 的 RMI 名称 */
    public static final String RMIName = "WC";
}


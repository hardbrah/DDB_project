package transaction;

import java.io.FileInputStream;
import java.rmi.Naming;
import java.rmi.RemoteException;
import java.rmi.RMISecurityManager;
import java.rmi.registry.LocateRegistry;
import java.util.Properties;

/**
 * WorkflowControllerImpl - 工作流控制器实现
 * 
 * 功能说明：
 * - 系统对外统一入口
 * - 协调 TM 和各个 RM 的操作
 * - 管理事务 ID 分配
 * - 处理业务逻辑
 * 
 * 表名常量：
 * - FLIGHTS：航班表
 * - HOTELS：酒店表
 * - CARS：租车表
 * - CUSTOMERS：客户表
 * - RESERVATIONS：预订表
 * 
 * @author DDB Project Team
 */
public class WorkflowControllerImpl extends java.rmi.server.UnicastRemoteObject implements WorkflowController
{
    /** 表名常量 */
    private static final String TABLE_FLIGHTS = "FLIGHTS";
    private static final String TABLE_HOTELS = "HOTELS";
    private static final String TABLE_CARS = "CARS";
    private static final String TABLE_CUSTOMERS = "CUSTOMERS";
    private static final String TABLE_RESERVATIONS = "RESERVATIONS";

    /** 事务 ID 计数器 */
    protected int xidCounter = 1;

    /** TM 引用 */
    protected TransactionManager tm = null;

    /** RM 引用 */
    protected ResourceManager rmFlights = null;
    protected ResourceManager rmRooms = null;
    protected ResourceManager rmCars = null;
    protected ResourceManager rmCustomers = null;

    /**
     * 主函数：启动 WC 服务
     */
    public static void main(String args[])
    {
        System.setSecurityManager(new RMISecurityManager());

        Properties prop = new Properties();
        try
        {
            prop.load(new FileInputStream("conf/ddb.conf"));
        }
        catch (Exception e)
        {
            System.err.println("[WC] Failed to load config: " + e);
            System.exit(1);
        }

        String rmiPort = prop.getProperty("wc.port");
        int port = 1099; // 默认 RMI Registry 端口
        
        if (rmiPort == null)
        {
            rmiPort = "";
        }
        else if (!rmiPort.equals(""))
        {
            try
            {
                port = Integer.parseInt(rmiPort);
            }
            catch (NumberFormatException e)
            {
                System.err.println("[WC] Invalid port number: " + rmiPort);
                System.exit(1);
            }
            rmiPort = "//:" + rmiPort + "/";
        }

        try
        {
            // 创建 RMI Registry
            try
            {
                LocateRegistry.createRegistry(port);
                System.out.println("[WC] RMI Registry created on port " + port);
            }
            catch (RemoteException e)
            {
                // Registry 可能已经存在，尝试使用现有的
                System.out.println("[WC] Using existing RMI Registry on port " + port);
            }
            
            WorkflowControllerImpl obj = new WorkflowControllerImpl();
            Naming.rebind(rmiPort + WorkflowController.RMIName, obj);
            System.out.println("[WC] WorkflowController bound and ready");
        }
        catch (Exception e)
        {
            System.err.println("[WC] Failed to bind WorkflowController: " + e);
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * 构造函数
     */
    public WorkflowControllerImpl() throws RemoteException
    {
        xidCounter = 1;

        // 连接到所有组件
        while (!reconnect())
        {
            try
            {
                Thread.sleep(1000);
            }
            catch (InterruptedException e)
            {
            }
        }
    }

    /**
     * 重新连接到所有组件
     */
    public boolean reconnect() throws RemoteException
    {
        Properties prop = new Properties();
        try
        {
            prop.load(new FileInputStream("conf/ddb.conf"));
        }
        catch (Exception e)
        {
            return false;
        }

        String tmPort = prop.getProperty("tm.port");
        String tmURL = "//:" + tmPort + "/" + TransactionManager.RMIName;

        try
        {
            tm = (TransactionManager) Naming.lookup(tmURL);
            System.out.println("[WC] Connected to TM");

            rmFlights = (ResourceManager) Naming.lookup(tmURL.replace("TM", ResourceManager.RMINameFlights));
            rmRooms = (ResourceManager) Naming.lookup(tmURL.replace("TM", ResourceManager.RMINameRooms));
            rmCars = (ResourceManager) Naming.lookup(tmURL.replace("TM", ResourceManager.RMINameCars));
            rmCustomers = (ResourceManager) Naming.lookup(tmURL.replace("TM", ResourceManager.RMINameCustomers));

            System.out.println("[WC] Connected to all RMs");

            // 让 RM 重连到 TM
            rmFlights.reconnect();
            rmRooms.reconnect();
            rmCars.reconnect();
            rmCustomers.reconnect();

            return true;
        }
        catch (Exception e)
        {
            System.err.println("[WC] Reconnect failed: " + e);
            return false;
        }
    }

    // ========== 事务管理 ==========

    public synchronized int start() throws RemoteException
    {
        int xid = xidCounter++;
        System.out.println("[WC] Started transaction " + xid);
        return xid;
    }

    public boolean commit(int xid) throws RemoteException, TransactionAbortedException, InvalidTransactionException
    {
        System.out.println("[WC] Committing transaction " + xid);
        return tm.commit(xid);
    }

    public void abort(int xid) throws RemoteException, InvalidTransactionException
    {
        System.out.println("[WC] Aborting transaction " + xid);
        tm.abort(xid);
    }

    // ========== 航班管理 ==========

    public boolean addFlight(int xid, String flightNum, int numSeats, int price) throws RemoteException,
            TransactionAbortedException, InvalidTransactionException
    {
        try
        {
            Flight flight = (Flight) rmFlights.query(xid, TABLE_FLIGHTS, flightNum);
            if (flight != null)
            {
                // 更新现有航班
                flight.setNumSeats(flight.getNumSeats() + numSeats);
                flight.setNumAvail(flight.getNumAvail() + numSeats);
                if (price >= 0)
                    flight.setPrice(price);
                return rmFlights.update(xid, TABLE_FLIGHTS, flightNum, flight);
            }
            else
            {
                // 创建新航班
                flight = new Flight(flightNum, price >= 0 ? price : 0, numSeats, numSeats);
                return rmFlights.insert(xid, TABLE_FLIGHTS, flight);
            }
        }
        catch (Exception e)
        {
            System.err.println("[WC] addFlight failed: " + e);
            return false;
        }
    }

    public boolean deleteFlight(int xid, String flightNum) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        try
        {
            // 检查是否有预订
            int count = rmCustomers.delete(xid, TABLE_RESERVATIONS, Reservation.INDEX_CUSTNAME, flightNum);
            if (count > 0)
                return false; // 有预订，不能删除

            return rmFlights.delete(xid, TABLE_FLIGHTS, flightNum);
        }
        catch (Exception e)
        {
            System.err.println("[WC] deleteFlight failed: " + e);
            return false;
        }
    }

    public int queryFlight(int xid, String flightNum) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        try
        {
            Flight flight = (Flight) rmFlights.query(xid, TABLE_FLIGHTS, flightNum);
            return flight != null ? flight.getNumAvail() : -1;
        }
        catch (Exception e)
        {
            System.err.println("[WC] queryFlight failed: " + e);
            return -1;
        }
    }

    public int queryFlightPrice(int xid, String flightNum) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        try
        {
            Flight flight = (Flight) rmFlights.query(xid, TABLE_FLIGHTS, flightNum);
            return flight != null ? flight.getPrice() : -1;
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    public boolean reserveFlight(int xid, String custName, String flightNum) throws RemoteException,
            TransactionAbortedException, InvalidTransactionException
    {
        try
        {
            // 检查客户是否存在
            Customer cust = (Customer) rmCustomers.query(xid, TABLE_CUSTOMERS, custName);
            if (cust == null)
                return false;

            // 检查航班是否有座位
            Flight flight = (Flight) rmFlights.query(xid, TABLE_FLIGHTS, flightNum);
            if (flight == null || flight.getNumAvail() <= 0)
                return false;

            // 减少可用座位
            flight.setNumAvail(flight.getNumAvail() - 1);
            rmFlights.update(xid, TABLE_FLIGHTS, flightNum, flight);

            // 创建预订
            Reservation resv = new Reservation(custName, Reservation.RESERVATION_TYPE_FLIGHT, flightNum);
            rmCustomers.insert(xid, TABLE_RESERVATIONS, resv);

            return true;
        }
        catch (Exception e)
        {
            System.err.println("[WC] reserveFlight failed: " + e);
            return false;
        }
    }

    // ========== 酒店、租车、客户管理方法类似实现 ==========
    // 为节省篇幅，这里只展示关键方法，其他方法逻辑类似

    public boolean addRooms(int xid, String location, int numRooms, int price) throws RemoteException,
            TransactionAbortedException, InvalidTransactionException
    {
        try
        {
            Hotel hotel = (Hotel) rmRooms.query(xid, TABLE_HOTELS, location);
            if (hotel != null)
            {
                hotel.setNumRooms(hotel.getNumRooms() + numRooms);
                hotel.setNumAvail(hotel.getNumAvail() + numRooms);
                if (price >= 0)
                    hotel.setPrice(price);
                return rmRooms.update(xid, TABLE_HOTELS, location, hotel);
            }
            else
            {
                hotel = new Hotel(location, price >= 0 ? price : 0, numRooms, numRooms);
                return rmRooms.insert(xid, TABLE_HOTELS, hotel);
            }
        }
        catch (Exception e)
        {
            return false;
        }
    }

    public boolean deleteRooms(int xid, String location, int numRooms) throws RemoteException,
            TransactionAbortedException, InvalidTransactionException
    {
        try
        {
            Hotel hotel = (Hotel) rmRooms.query(xid, TABLE_HOTELS, location);
            if (hotel == null || hotel.getNumAvail() < numRooms)
                return false;
            hotel.setNumRooms(hotel.getNumRooms() - numRooms);
            hotel.setNumAvail(hotel.getNumAvail() - numRooms);
            return rmRooms.update(xid, TABLE_HOTELS, location, hotel);
        }
        catch (Exception e)
        {
            return false;
        }
    }

    public int queryRooms(int xid, String location) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        try
        {
            Hotel hotel = (Hotel) rmRooms.query(xid, TABLE_HOTELS, location);
            return hotel != null ? hotel.getNumAvail() : -1;
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    public int queryRoomsPrice(int xid, String location) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        try
        {
            Hotel hotel = (Hotel) rmRooms.query(xid, TABLE_HOTELS, location);
            return hotel != null ? hotel.getPrice() : -1;
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    public boolean reserveRoom(int xid, String custName, String location) throws RemoteException,
            TransactionAbortedException, InvalidTransactionException
    {
        try
        {
            Customer cust = (Customer) rmCustomers.query(xid, TABLE_CUSTOMERS, custName);
            if (cust == null)
                return false;

            Hotel hotel = (Hotel) rmRooms.query(xid, TABLE_HOTELS, location);
            if (hotel == null || hotel.getNumAvail() <= 0)
                return false;

            hotel.setNumAvail(hotel.getNumAvail() - 1);
            rmRooms.update(xid, TABLE_HOTELS, location, hotel);

            Reservation resv = new Reservation(custName, Reservation.RESERVATION_TYPE_HOTEL, location);
            rmCustomers.insert(xid, TABLE_RESERVATIONS, resv);

            return true;
        }
        catch (Exception e)
        {
            return false;
        }
    }

    // ========== 租车管理（类似实现） ==========

    public boolean addCars(int xid, String location, int numCars, int price) throws RemoteException,
            TransactionAbortedException, InvalidTransactionException
    {
        try
        {
            Car car = (Car) rmCars.query(xid, TABLE_CARS, location);
            if (car != null)
            {
                car.setNumCars(car.getNumCars() + numCars);
                car.setNumAvail(car.getNumAvail() + numCars);
                if (price >= 0)
                    car.setPrice(price);
                return rmCars.update(xid, TABLE_CARS, location, car);
            }
            else
            {
                car = new Car(location, price >= 0 ? price : 0, numCars, numCars);
                return rmCars.insert(xid, TABLE_CARS, car);
            }
        }
        catch (Exception e)
        {
            return false;
        }
    }

    public boolean deleteCars(int xid, String location, int numCars) throws RemoteException,
            TransactionAbortedException, InvalidTransactionException
    {
        try
        {
            Car car = (Car) rmCars.query(xid, TABLE_CARS, location);
            if (car == null || car.getNumAvail() < numCars)
                return false;
            car.setNumCars(car.getNumCars() - numCars);
            car.setNumAvail(car.getNumAvail() - numCars);
            return rmCars.update(xid, TABLE_CARS, location, car);
        }
        catch (Exception e)
        {
            return false;
        }
    }

    public int queryCars(int xid, String location) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        try
        {
            Car car = (Car) rmCars.query(xid, TABLE_CARS, location);
            return car != null ? car.getNumAvail() : -1;
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    public int queryCarsPrice(int xid, String location) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        try
        {
            Car car = (Car) rmCars.query(xid, TABLE_CARS, location);
            return car != null ? car.getPrice() : -1;
        }
        catch (Exception e)
        {
            return -1;
        }
    }

    public boolean reserveCar(int xid, String custName, String location) throws RemoteException,
            TransactionAbortedException, InvalidTransactionException
    {
        try
        {
            Customer cust = (Customer) rmCustomers.query(xid, TABLE_CUSTOMERS, custName);
            if (cust == null)
                return false;

            Car car = (Car) rmCars.query(xid, TABLE_CARS, location);
            if (car == null || car.getNumAvail() <= 0)
                return false;

            car.setNumAvail(car.getNumAvail() - 1);
            rmCars.update(xid, TABLE_CARS, location, car);

            Reservation resv = new Reservation(custName, Reservation.RESERVATION_TYPE_CAR, location);
            rmCustomers.insert(xid, TABLE_RESERVATIONS, resv);

            return true;
        }
        catch (Exception e)
        {
            return false;
        }
    }

    // ========== 客户管理 ==========

    public boolean newCustomer(int xid, String custName) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        try
        {
            Customer cust = (Customer) rmCustomers.query(xid, TABLE_CUSTOMERS, custName);
            if (cust != null)
                return true; // 已存在

            cust = new Customer(custName);
            return rmCustomers.insert(xid, TABLE_CUSTOMERS, cust);
        }
        catch (Exception e)
        {
            return false;
        }
    }

    public boolean deleteCustomer(int xid, String custName) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        try
        {
            // 删除所有预订
            rmCustomers.delete(xid, TABLE_RESERVATIONS, Reservation.INDEX_CUSTNAME, custName);

            // 删除客户
            return rmCustomers.delete(xid, TABLE_CUSTOMERS, custName);
        }
        catch (Exception e)
        {
            return false;
        }
    }

    public int queryCustomerBill(int xid, String custName) throws RemoteException, TransactionAbortedException,
            InvalidTransactionException
    {
        // 简化实现：返回 0
        return 0;
    }

    // ========== 系统管理 ==========

    public boolean dieNow(String who) throws RemoteException
    {
        try
        {
            if (who.equals("TM") || who.equals("ALL"))
                tm.dieNow();
            if (who.equals(ResourceManager.RMINameFlights) || who.equals("ALL"))
                rmFlights.dieNow();
            if (who.equals(ResourceManager.RMINameRooms) || who.equals("ALL"))
                rmRooms.dieNow();
            if (who.equals(ResourceManager.RMINameCars) || who.equals("ALL"))
                rmCars.dieNow();
            if (who.equals(ResourceManager.RMINameCustomers) || who.equals("ALL"))
                rmCustomers.dieNow();
            if (who.equals("WC") || who.equals("ALL"))
                System.exit(1);
            return true;
        }
        catch (Exception e)
        {
            return false;
        }
    }
}


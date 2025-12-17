package transaction;

import java.io.FileInputStream;
import java.rmi.Naming;
import java.util.Properties;

/**
 * Client - 测试客户端
 * 
 * 功能说明：
 * - 演示如何使用 WorkflowController API
 * - 测试基本的预订流程
 * 
 * @author DDB Project Team
 */
public class Client
{
    public static void main(String args[])
    {
        Properties prop = new Properties();
        try
        {
            prop.load(new FileInputStream("conf/ddb.conf"));
        }
        catch (Exception e)
        {
            System.err.println("[Client] Failed to load config: " + e);
            System.exit(1);
        }

        String rmiPort = prop.getProperty("wc.port");
        if (rmiPort == null)
        {
            rmiPort = "";
        }
        else if (!rmiPort.equals(""))
        {
            rmiPort = "//:" + rmiPort + "/";
        }

        WorkflowController wc = null;
        try
        {
            wc = (WorkflowController) Naming.lookup(rmiPort + WorkflowController.RMIName);
            System.out.println("[Client] Connected to WorkflowController");
        }
        catch (Exception e)
        {
            System.err.println("[Client] Cannot connect to WC: " + e);
            System.exit(1);
        }

        try
        {
            // 开始事务
            int xid = wc.start();
            System.out.println("[Client] Transaction " + xid + " started");

            // 创建客户
            if (wc.newCustomer(xid, "John"))
            {
                System.out.println("[Client] Customer 'John' created");
            }

            // 添加航班
            if (wc.addFlight(xid, "CA123", 100, 500))
            {
                System.out.println("[Client] Flight CA123 added (100 seats, $500)");
            }

            // 查询航班
            int seats = wc.queryFlight(xid, "CA123");
            System.out.println("[Client] Flight CA123 has " + seats + " available seats");

            // 预订航班
            if (wc.reserveFlight(xid, "John", "CA123"))
            {
                System.out.println("[Client] Flight CA123 reserved for John");
            }

            // 再次查询航班
            seats = wc.queryFlight(xid, "CA123");
            System.out.println("[Client] Flight CA123 now has " + seats + " available seats");

            // 添加酒店
            if (wc.addRooms(xid, "Beijing", 50, 300))
            {
                System.out.println("[Client] Hotel in Beijing added (50 rooms, $300)");
            }

            // 预订酒店
            if (wc.reserveRoom(xid, "John", "Beijing"))
            {
                System.out.println("[Client] Room in Beijing reserved for John");
            }

            // 提交事务
            if (wc.commit(xid))
            {
                System.out.println("[Client] Transaction " + xid + " committed successfully");
            }

            System.out.println("\n[Client] Test completed successfully!");
        }
        catch (Exception e)
        {
            System.err.println("[Client] Error: " + e);
            e.printStackTrace();
            System.exit(1);
        }
    }
}


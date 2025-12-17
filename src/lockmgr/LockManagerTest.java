package lockmgr;

import java.util.*;

/**
 * LockManagerTest - 锁管理器测试类
 * 
 * 功能说明：
 * - 测试死锁检测机制
 * - 测试锁升级机制
 * 
 * @author DDB Project Team
 */
class LockManagerTest
{
    static LockManager lm = new LockManager();

    public static void main(String[] args)
    {
        test1();
        test2();
    }

    /**
     * 测试 1：死锁检测
     * 
     * 场景：
     * - 事务 1：获取 a 的 READ 锁，等待 3 秒，请求 b 的 WRITE 锁
     * - 事务 2：获取 b 的 READ 锁，等待 10 毫秒，请求 a 的 WRITE 锁
     * 
     * 预期结果：事务 2 会因死锁超时而中止
     */
    static void test1()
    {
        System.out.println("\n=== Deadlock Test ===");

        Transaction t1 = new Transaction(1, "rl a sl 3000 wl b ua");
        Transaction t2 = new Transaction(2, "rl b sl 10 wl a ua");
        t1.start();
        t2.start();
        try
        {
            t1.join();
            t2.join();
        }
        catch (Exception e)
        {
        }

        System.out.println("=== Deadlock Test Completed ===\n");
    }

    /**
     * 测试 2：锁升级
     * 
     * 场景：
     * - 事务 1：获取 a 的 READ 锁，等待 10 毫秒，请求 a 的 WRITE 锁（升级）
     * - 事务 2：获取 a 的 READ 锁，等待 2 秒
     * 
     * 预期结果：事务 1 成功升级锁
     */
    static void test2()
    {
        System.out.println("\n=== Lock Conversion Test ===");
        Transaction t1 = new Transaction(1, "rl a sl 10 wl a ua");
        Transaction t2 = new Transaction(2, "rl a sl 2000 ua");
        t1.start();
        t2.start();
        try
        {
            t1.join();
            t2.join();
        }
        catch (Exception e)
        {
        }

        System.out.println("=== Lock Conversion Test Completed ===\n");
    }

    /**
     * Transaction - 模拟事务的线程
     * 
     * 操作码：
     * - rl <item>：请求 READ 锁
     * - wl <item>：请求 WRITE 锁
     * - ua：释放所有锁
     * - sl <ms>：休眠指定毫秒数
     */
    static class Transaction extends Thread
    {
        int xid;
        StringTokenizer st;

        public Transaction(int xid, String ops)
        {
            this.xid = xid;
            st = new StringTokenizer(ops);
        }

        public void run()
        {
            try
            {
                while (st.hasMoreTokens())
                {
                    String opcode = st.nextToken();

                    if (opcode.equalsIgnoreCase("rl"))
                    {
                        String param = st.nextToken();
                        lm.lock(xid, param, LockManager.READ);
                        System.out.println("Transaction " + xid + " got rl(" + param + ")");
                    }
                    else if (opcode.equalsIgnoreCase("wl"))
                    {
                        String param = st.nextToken();
                        lm.lock(xid, param, LockManager.WRITE);
                        System.out.println("Transaction " + xid + " got wl(" + param + ")");
                    }
                    else if (opcode.equalsIgnoreCase("ua"))
                    {
                        lm.unlockAll(xid);
                        System.out.println("Transaction " + xid + " unlocked all");
                    }
                    else if (opcode.equalsIgnoreCase("sl"))
                    {
                        String param = st.nextToken();
                        int sleepTime = Integer.parseInt(param);
                        try
                        {
                            this.sleep(sleepTime);
                        }
                        catch (InterruptedException ie)
                        {
                        }
                    }
                    else
                    {
                        System.out.println("Unknown opcode " + opcode);
                        break;
                    }
                }
            }
            catch (DeadlockException de)
            {
                System.out.println("Transaction " + xid + ": Deadlock detected!");
            }
            finally
            {
                lm.unlockAll(xid);
            }
        }
    }
}


package ir.value.use;

//暂时不用，之后优化
////Use对象池，减轻gd压力,复用不再使用的use对象
//public class UsePool {
//    private static final int POOL_SIZE=256;
//    private static final int MAX_SMALL_SIZE = 1024;
//    private static Deque<Use> pool=new ArrayDeque<>();
//    private static final ReentrantLock lock = new ReentrantLock();
//    static {
//        for(int i=0;i<POOL_SIZE;i++){
//            pool.offer(new Use());
//        }
//    }
//    //从对象池获取一个use对象
//    public static Use acquire(User parent,boolean isHead){
//        Use use;
//        lock.lock();
//        try{
//            use=pool.pollFirst();
//        }finally{
//            lock.unlock();
//        }
//        if(use==null)
//            use=new Use();
//        use.setParent(parent);
//        return use;
//    }
//    //将使用完的use对象放回对象池
//    public static  void release(Use use){
//        if(use==null){
//            return;
//        }
//        use.reset();
//        lock.lock();
//        try{
//            if(pool.size()<MAX_SMALL_SIZE)
//                pool.offer(use);
//        }finally{
//            lock.unlock();
//        }
//    }
//}

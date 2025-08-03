package ir.identity;

//指令的身份数字
public final class Opcode {
    private Opcode() {}
    public final static int Alloca=1,//栈上内存分布
                            Load=2,//从指针加载值
                            Store=3,//存储值到指针
                            GetElementPtr=4,//计算聚合类型元素地址
                            FAdd=5,//浮点加法
                            FSub=6,//浮点减法
                            FMUL=7,//浮点乘法
                            FDiv=8,//浮点除法
                            Add=9,//整数加法
                            Sub=10,//整数减法
                            Mul=11,//整数乘法
                            Div=12,//整数除法
                            Rem=13,//整数取模
                            Shl=14,//左移位
                            LShr=15,//逻辑右移
                            AShr=16,//算术右移
                            Trunc=17,//整数截断，用于整数类型间的转化，丢弃高位
                            ZExt=18,//扩展整数，用于将位数小的整数变成位数大的，高位补零
                            SExt=19,//符号扩展整数，高位补符号位
                            FPToInt=20,//浮点转整数
                            IntToFP=21,//整数转浮点
                            FPTrunc=22,//浮点截断
                            FPExt=23,//浮点扩展
                            PtrToInt=24,//指针转整数
                            //IntToPtr需要确保整数是64位
                            IntToPtr=25,//整数转指针
                            BitCast=26,//整数比较
                            FCmp=27,//浮点比较
                            ICmp=28,//类型转换，不改变位模式，只改变类型解释
                            Br=29,//条件/无条件跳转
                            Unreachable=30,//标记不可达
                            Call=31,//函数调用
                            Ret=32,//函数返回
                            VAArg=33,//可变参数
                            PHI=34,//ssa的phi节点
                            And=35,//按位与
                            Or=36,//按位或
                            Xor=37,//按位异或
                            Neg=38,//取负
                            Not=39,//按位取反
                            FNeg=40//浮点取负
                            ;

    public static boolean isCast(int opcode) {
        return Trunc<=opcode && opcode <= BitCast;
    }

    public static boolean isFloat(int opcode) {
        return opcode >= FAdd+ValueType.InstructionVal && opcode <= FDiv+ValueType.InstructionVal
                ||opcode==IntToFP+ValueType.InstructionVal
                ||opcode==FNeg+ValueType.InstructionVal;
    }


    public static String getOperate(int opcode) {
        return switch (opcode){
            case Alloca -> "alloca";
            case Load -> "load";
            case Store-> "store";
            case GetElementPtr -> "getElementPtr";
            case FAdd -> "fadd";
            case FSub -> "fsub";
            case FMUL -> "fmul";
            case FDiv -> "div";
            case Add -> "add";
            case Sub -> "sub";
            case Mul -> "mul";
            case Div -> "div";
            case Rem -> "rem";
            case Shl -> "shl";
            case LShr -> "lshr";
            case AShr -> "ashr";
            case Trunc -> "trunc";
            case ZExt -> "zext";
            case SExt -> "sext";
            case FPToInt -> "fptoint";
            case IntToFP -> "inttofp";
            case FPTrunc -> "fptrunc";
            case FPExt -> "fpext";
            case PtrToInt -> "ptrtoint";
            case IntToPtr -> "inttoprt";
            case BitCast -> "bitcast";
            case FCmp -> "fcmp";
            case ICmp -> "icmp";
            case Br -> "br";
            case Unreachable -> "unreachable";
            case Call -> "call";
            case Ret -> "ret";
            case VAArg -> "vaarg";
            case PHI -> "phi";
            case And -> "and";
            case Or -> "or";
            case Xor -> "xor";
            case Neg -> "neg";
            case Not-> "not";
            case FNeg -> "fneg";
            default -> throw new IllegalArgumentException("Invalid opcode: " + opcode);
        };
    }
}

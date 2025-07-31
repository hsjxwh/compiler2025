package asm.identity;
//指令类型
public final class AsmOpcode {
    public static final int sw=0,//存字
        lw=1,//取字
        sd=2,//存储双字
        ld=3,//取双字
        add=4,//寄存器加法
        addi=5,//立即数加法，结构64位
        subw=6,//寄存器减法
        fcvt_s_w=7,//有符号整数转float
        fcvt_w_s=8,//浮点数转有符号整数
        fmv_s_x=9,//在不改变位模式的情况下将整数寄存器的值直接赋值到浮点寄存器
        seq =10,//整数等于
        sge=11,//整数大于等于
        sne=12,//整数不等
        sgt=13,//整数大于
        feq_s=14,//单精度比较相等
        flt_s=15,//单精度浮点小于
        fle_s=16,//单精度小于等于
        la=17,//加载地址
        bnez=18,//不为0跳转
        beqz=19,//为零跳转
        j=20,//无条件跳转
        ret=21,//返回指令
        flw=22,//单精度浮点从栈中加载数据
        fsw=23,//单精度浮点从寄存器存到栈中,
        andw =24,//整数寄存器与
        orw =25,//整数寄存器或
        xorw =26,//整数寄存器异或
        mulw=27,//整数寄存器乘法
        divw=28,//整数寄存器除法
        remw=29,//整数寄存器取余
        li=30,//加载立即数到寄存器
        call=31,//调用函数指令
        fsgnjn_s=32,//单精度浮点取负
        fadd_s=33,//浮点加法
        fsub_s=34,//浮点减法
        fmul_s=35,//浮点乘法
        fdiv_s=36,//浮点除法
        sllw=37,//整数寄存器左移
        srlw=38,//整数寄存器逻辑右移
        sraw=39,//整数寄存器
        slliw=41,//立即数左移
        srliw=42,//立即数逻辑右移
        sraiw=43,//立即数算数右移
        addw=44,//寄存器的32位加法
        mv=45,//整数寄存器之间值的移动
        fmv_s=46,//浮点寄存器之间的移动
        addiw=47,//立即数加法，结果32位
        fld=48,//加载栈空间的指到浮点寄存器当中
        fsd=49,//将浮点寄存器的内容加载到栈空间当中
        slt=50,//整数小于
        sle=51//整数小于等于
    ;

    public static String getOperate(int opcode){
        return switch(opcode){
            case sw -> "sw";
            case lw -> "lw";
            case sd -> "sd";
            case ld -> "ld";
            case add -> "add";
            case addi -> "addi";
            case subw -> "subw";
            case fcvt_s_w -> "fcvt.s.w";
            case fcvt_w_s -> "fcvt.w.s";
            case fmv_s_x -> "fmv.s.x";
            case seq -> "beq";
            case sne-> "sne";
            case feq_s-> "feq.s";
            case flt_s-> "flt.s";
            case fle_s-> "fle.s";
            case la -> "la";
            case bnez -> "bnez";
            case beqz -> "beqz";
            case j -> "j";
            case ret -> "ret";
            case flw -> "flw";
            case fsw -> "fsw";
            case andw -> "andw";
            case orw -> "orw";
            case xorw -> "xorw";
            case mulw -> "mulw";
            case divw -> "divw";
            case remw -> "remw";
            case li -> "li";
            case call -> "call";
            case fsgnjn_s-> "fsgnjn.s";
            case fadd_s-> "fadd.s";
            case fsub_s-> "fsub.s";
            case fmul_s-> "fmul.s";
            case fdiv_s-> "fdiv.s";
            case sllw -> "sllw";
            case srlw -> "srlw";
            case sraw -> "sraw";
            case slliw -> "slliw";
            case srliw -> "srliw";
            case sraiw -> "sraiw";
            case addw -> "addw";
            case mv -> "mv";
            case fmv_s-> "fmv.s";
            case addiw -> "addiw";
            case fld -> "fld";
            case fsd -> "fsd";
            case slt-> "slt";
            case sle -> "sle";
            case sgt-> "sgt";
            case sge-> "sge";
            default -> throw new RuntimeException("Unknown opcode " + opcode);
        };
    }

    //是否是跳转指令
    public static boolean isJump(int opcode){
        return opcode==j||opcode==beqz||opcode==bnez;
    }

    //当某条指令的某个操作数被分配了寄存器的时候，判断需不需要将操作数存储到寄存器，比如说加载立即数的伪指令li不需要插入将值放到寄存器的指令，整数和浮点之间的转换比叫特殊，他的结果寄存器不用将操作数存储到寄存器
    public static boolean ifNeedStoreToRegister(int opcode){
        return !(opcode==la||opcode==li||opcode==lw||opcode==flw||opcode==ld);
    }

    //判断指令的第二个操作数是否需要把栈空间的值存到寄存器里面
    public static boolean ifOperand2NeedStoreToRegister(int opcode){
        return !(opcode==lw||opcode==ld||opcode==flw||opcode==sw||opcode==fsw||opcode==sd||opcode==fld||opcode==fsd);
    }
}

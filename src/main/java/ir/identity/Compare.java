package ir.identity;
//比较符号
public final class Compare {
    private Compare() {}
    public static final int EQ=0,//整型想的
                        NEQ=1,//整型不等
                        SGT=3,//整型大于
                        SGE=4,//整型大于等于
                        SLT=5,//整型小于
                        SLE=6,//整型小于等于
                        FEQ=7,//浮点相等
                        FNEQ=8,//浮点不等,相当于llvm的浮点无序不相等，其他浮点比较是有序比较
                        FSGT=9,//浮点大于
                        FSGE=10,//浮点大于等于
                        FSLT=11,//浮点小于
                        FSLE=12//浮点等于
                        ;

    //是否是浮点比较
    public static boolean isFComp(int opcode){
        return opcode>=FEQ&&opcode<=FSLE;
    }

    public static String getOperate(int opcode) {
        return switch (opcode){
            case EQ -> "eq";
            case NEQ -> "neq";
            case SGT -> "sgt";
            case SGE -> "sge";
            case SLT -> "slt";
            case SLE -> "sle";
            case FEQ -> "feq";
            case FNEQ -> "fneq";
            case FSGT -> "fsgt";
            case FSGE -> "fsge";
            case FSLT -> "fslt";
            case FSLE -> "fsle";
            default -> throw new IllegalArgumentException("Unknown opcode: " + opcode);
        };
    }
}

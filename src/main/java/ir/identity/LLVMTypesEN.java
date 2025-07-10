package ir.identity;
//不同类型的身份数字
//整数会支持不同的位宽，因此用IntegerTypeBit统一代表不同位宽的整型的标识
public final class LLVMTypesEN{
    private LLVMTypesEN() {}
    public static final int VoidType=0,//void类型修饰符
                FloatType32=1,//浮点数类型修饰符
                IntegerTypeBit=2,//整型修饰符
                ArrayType=3,//数组类型，没写
                FunctionTyType=4,//函数返回值，没写
                LabelType=5,     //标签类
                PointerType=6,      //指针类型
                DoubleType64=7      //双精度浮点
                ;//指针类型
}

package ir.identity;
//存放Value类划分更详细的子类型的代表数字
public final class ValueType {
    private ValueType() {}

    public final static int ArgumentVal=1,//函数参数
                        GlobalVariableVal=2,//全局变量
                        ConstantIntVal=3,//整型常量
                        ConstantFPVal=4,//浮点常量
                        ConstantExprVal=5,//常量表达式
                        ConstantArrayVal=6,//常量数组
                        FunctionVal=7,//函数声明定义
                        UndefValueVal=8,//无法到达
                        ArrayVal=9,//数组类型
                        PointerVal=10,//指针类型,
                        IntVal=11,//整型
                        FPVal=12,//浮点型
                        BasicBlockVal=13,//表示基本块类型
                        BlockAddressVal=14,//块地址
//                        VectorType=15,//向量
//                        ConstantVectorVa=16//整型向量
                        InstructionVal=17//函数基类
                        ;
}

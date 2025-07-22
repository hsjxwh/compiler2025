package ir.type;


import ir.LLVMContext;
import ir.identity.LLVMTypesEN;

//定义数据或内存的布局和操作语义
public class LLVMType{
    LLVMContext llvmContext;
    //枚举类型
    final int type;
    //复合类型子元素类型数量
    int numberContainedTypes;
    //符合类型中子元素对应的类型
    //采用内联存储的模式
    Object containedTypes;
    int subClassData;
    //对齐方式
    private int alignment = 4;
    private int asmAlignment=0;

    //位宽
    protected int bitNum;
    public LLVMType(LLVMContext llvmContext,int type){
        this.llvmContext = llvmContext;
        this.type = type;
    }

    //获得所有子类型
    public LLVMType[] getAllType(){
        return (LLVMType[])containedTypes;
    }

    public boolean isLabel(){
        return type== LLVMTypesEN.LabelType;
    }

    public boolean isInteger(){
        return this==llvmContext.getInt32()||this==llvmContext.getInt1();
    }

    public boolean isFloat(){
        return this==llvmContext.getFloat32();
    }

    public boolean isDouble(){
        return type==LLVMTypesEN.DoubleType64;
    }

    public boolean isFPOrDP(){
        return type==LLVMTypesEN.FloatType32||type==LLVMTypesEN.DoubleType64;
    }

    public boolean isVoid(){
        return type==LLVMTypesEN.VoidType;
    }

    //判断浮点数是否符和IEEE754标准
    public boolean isIEEELikeFPTy(){
        return type==LLVMTypesEN.FloatType32;
    }

    //获取浮点数尾数位数
    public int getFPMantissa(){
        if(type==LLVMTypesEN.FloatType32){
            return 23;
        }
        return 0;
    }

    //判断是否是可直接在寄存器或者内存直接操作的数据类型
    public  boolean isFirstClassType(){
        return type!=LLVMTypesEN.FunctionTyType&&type!=LLVMTypesEN.VoidType;
    }

    public boolean isAggregateType(){
        return type==LLVMTypesEN.ArrayType;
    }

    public boolean isFunctionTyType(){
        return type==LLVMTypesEN.FunctionTyType;
    }

    //判断是否是可以世界放入寄存器或内存的原子类型
    public boolean isSingleValueType(){
        return isFirstClassType()&&type!=LLVMTypesEN.ArrayType;
    }

//    //大小是否确定
//    public boolean isSized(){
//        if(type==LLVMTypesEN.FloatType32||type==LLVMTypesEN.IntegerTypeBit){
//            return true;
//        }
//        if(type==LLVMTypesEN.ArrayType){
//            return ((ArrayType) this).getElementNum() > 0;
//        }
//        return false;
//    }

    public boolean isPointerType(){
        return type==LLVMTypesEN.PointerType;
    }

    public int getSubClassData() {
        return subClassData;
    }

    public void setSubClassData(int subClassData) {
        this.subClassData = subClassData;
    }

    public int getType() {
        return type;
    }

    public void setLlvmContext(LLVMContext llvmContext) {
        this.llvmContext = llvmContext;
    }

    public LLVMContext getLlvmContext() {
        return llvmContext;
    }

    public int getBitNum() {
        return bitNum;
    }

    public int getAlignment() {
        return alignment;
    }

    public void setAlignment(int alignment) {
        this.alignment = alignment;
    }

    public int getAsmAlignment(){
        if(asmAlignment==0)
            asmAlignment=  (int)(Math.log(alignment)/Math.log(2));
        return asmAlignment;
    }

    public void setBitNum(int bitNum) {
        this.bitNum = bitNum;
    }

    public String printInform(){
        if(type==LLVMTypesEN.VoidType){
            return "void";
        }
        return null;
    }
}

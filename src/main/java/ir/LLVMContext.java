package ir;


import ir.identity.Compare;
import ir.identity.LLVMTypesEN;
import ir.identity.Opcode;
import ir.type.*;
import ir.value.Value;
import ir.value.constant.*;

import java.util.HashMap;
import java.util.Objects;

//编译上下文
public class LLVMContext {
    //类型常量池
    private final LLVMType double64;
    private final LLVMType float32;
    private final LLVMType voidType;
    private final LLVMType int32;
    private final LLVMType int1;
    private final LLVMType label;
    private final HashMap<ArrayTypeKey,ArrayType> arrayTypes;
    private final HashMap<FunctionTypeKey, FunctionType> functionType;
    private final HashMap<LLVMType,PointerType> pointerTypes;
    //值常量
    private final HashMap<Float, ConstantFloat> constFloats;
//    private final HashMap<Double, ConstantDouble> constDoubles;
    private final HashMap<ArrayKey, ConstArray> constArrays;
    private final HashMap<ConstantIntKey,ConstantInt> constInts;
    private final HashMap<ConstantExprKey, Constant> constantExprs;
    private final ConstantInt int1True;
    private final ConstantInt int1False;
    private boolean discardValueNames=false;

    //创造对象的时候生成每个类型的唯一实例
    public LLVMContext(){
        double64=new DoubleType(this);
        float32=new FloatType(this);
        voidType=new LLVMType(this,LLVMTypesEN.VoidType);
        label=new LLVMType(this,LLVMTypesEN.LabelType);
        int32=new IntegerType(this,32);
        int1=new IntegerType(this,1);
        int1False=ConstantInt.getFalse(int1);
        int1True=ConstantInt.getTrue(int1);
        arrayTypes=new HashMap<>();
        functionType=new HashMap<>();
        pointerTypes=new HashMap<>();
        constFloats=new HashMap<>();
        constArrays=new HashMap<>();
        constInts=new HashMap<>();
        constantExprs=new HashMap<>();
    }

    public boolean shouldDiscardValueNames(){
        return discardValueNames;
    }


    public void setDiscardValueNames(boolean discardValueNames) {
        this.discardValueNames = discardValueNames;
    }

    public LLVMType getDouble64() {
        return double64;
    }

    public LLVMType getFloat32() {
        return float32;
    }

    public LLVMType getInt32() {
        return int32;
    }

    public LLVMType getVoidType() {
        return voidType;
    }

    public LLVMType getInt1() {
        return int1;
    }

    public LLVMType getLabelType() {
        return label;
    }

    public Constant getTrue(){
        return int1True;
    }

    public Constant getFalse(){
        return int1False;
    }

    // 获取截断常量表达式
    public Constant getConstantTrunc(Constant constant, LLVMType destType, boolean onlyIfReduced) {
        return getConstantCast(Opcode.Trunc, constant, destType, onlyIfReduced);
    }

    // 获取整型转指针常量表达式
    public Constant getConstantIntToPtr(Constant constant, LLVMType destType, boolean onlyIfReduced) {
        return getConstantCast(Opcode.IntToPtr, constant, destType, onlyIfReduced);
    }

    // 获取位转换常量表达式
    public Constant getConstantBitCast(Constant constant, LLVMType destType, boolean onlyIfReduced) {
        return getConstantCast(Opcode.BitCast, constant, destType, onlyIfReduced);
    }

    // 获取指针转整型常量表达式
    public Constant getConstantPtrToInt(Constant constant, LLVMType destType, boolean onlyIfReduced) {
        return getConstantCast(Opcode.PtrToInt, constant, destType, onlyIfReduced);
    }

    //获取所有常量转换表达式
    public Constant getConstantCast(int opcode,Constant constant,LLVMType destTy,boolean onlyIfReduced) {
        Constant[] constants=new Constant[]{constant};
        ConstantExprKey key=new ConstantExprKey(destTy,constants,opcode);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getCast(opcode,constant,destTy,onlyIfReduced));
    }

    // 获取浮点常量比较表达式（等于）
    public Constant getConstantFCmpEQ(Constant LHS, Constant RHS) {
        return getConstantFCmp(Compare.FEQ, LHS, RHS);
    }

    // 获取浮点常量比较表达式（不等于）
    public Constant getConstantFCmpNE(Constant LHS, Constant RHS) {
        return getConstantFCmp(Compare.FNEQ, LHS, RHS);
    }

    // 获取浮点常量比较表达式（大于）
    public Constant getConstantFCmpSGT(Constant LHS, Constant RHS) {
        return getConstantFCmp(Compare.FSGT, LHS, RHS);
    }

    // 获取浮点常量比较表达式（大于等于）
    public Constant getConstantFCmpSGE(Constant LHS, Constant RHS) {
        return getConstantFCmp(Compare.FSGE, LHS, RHS);
    }

    // 获取浮点常量比较表达式（小于）
    public Constant getConstantFCmpSLT(Constant LHS, Constant RHS) {
        return getConstantFCmp(Compare.FSLT, LHS, RHS);
    }

    // 获取浮点常量比较表达式（小于等于）
    public Constant getConstantFCmpSLE(Constant LHS, Constant RHS) {
        return getConstantFCmp(Compare.FSLE, LHS, RHS);
    }

    //浮点比较
    public Constant getConstantFCmp(int compare,Constant c1, Constant c2) {
        Constant[] constants=new Constant[]{c1,c2};
        ConstantExprKey key=new ConstantExprKey(int1,constants,Opcode.FCmp);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getFCmp(compare,constants));
    }

    // 获取整型常量比较表达式（等于）
    public Constant getConstantICmpEQ(Constant LHS, Constant RHS) {
        return getConstantICmp(Compare.EQ, LHS, RHS);
    }

    // 获取整型常量比较表达式（不等于）
    public Constant getConstantICmpNE(Constant LHS, Constant RHS) {
        return getConstantICmp(Compare.NEQ, LHS, RHS);
    }

    // 获取整型常量比较表达式（大于）
    public Constant getConstantICmpSGT(Constant LHS, Constant RHS) {
        return getConstantICmp(Compare.SGT, LHS, RHS);
    }

    // 获取整型常量比较表达式（大于等于）
    public Constant getConstantICmpSGE(Constant LHS, Constant RHS) {
        return getConstantICmp(Compare.SGE, LHS, RHS);
    }

    // 获取整型常量比较表达式（小于）
    public Constant getConstantICmpSLT(Constant LHS, Constant RHS) {
        return getConstantICmp(Compare.SLT, LHS, RHS);
    }

    // 获取整型常量比较表达式（小于等于）
    public Constant getConstantICmpSLE(Constant LHS, Constant RHS) {
        return getConstantICmp(Compare.SLE, LHS, RHS);
    }

    //常量比较
    public Constant getConstantICmp(int compare,Constant constant1,Constant constant2){
        Constant[] constants=new Constant[]{constant1,constant2};
        ConstantExprKey key = new ConstantExprKey(int1, constants, Opcode.ICmp);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getICmp(compare,constants));
    }

    //获取常量指针
    //第一个参数是基指针指向的类型，第二个参数是基指针，带三个是索引列表
    public Constant getGetElementPtr(LLVMType type,Constant constant,SmallVector<Value> indices,LLVMType onlyIfReduced) {
        Constant[] constants=new Constant[indices.getSize()+1];
        constants[0]=constant;
        indices.initOtherValueArray(constants,1);
        ConstantExprKey key=new ConstantExprKey(type,constants, Opcode.GetElementPtr);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getGetElementPtr(type,constant,indices,onlyIfReduced));
    }

    //获取常量加法
    public Constant getConstantAdd(Constant constant1,Constant constant2){
        Constant[] constants=new Constant[]{constant1,constant2};
        ConstantExprKey key=new ConstantExprKey(constants[0].getType(),constants, Opcode.Add);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getAdd(constants));
    }

    //获取常量减法
    public Constant getConstantSub(Constant constant1,Constant constant2) {
        Constant[] constants=new Constant[]{constant1,constant2};
        ConstantExprKey key=new ConstantExprKey(constant1.getType(),constants, Opcode.Sub);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getSub(constants));
    }

    //获取常量乘法表达时式子
    public Constant getConstantMul(Constant constant1,Constant constant2){
        Constant[] constants=new Constant[]{constant1,constant2};
        ConstantExprKey key=new ConstantExprKey(constants[0].getType(),constants, Opcode.Mul);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getMul(constants));
    }

    //获取左移常量表达式
    public Constant getConstantShl(Constant constant1,Constant constant2){
        Constant[] constants=new Constant[]{constant1,constant2};
        ConstantExprKey key=new ConstantExprKey(constants[0].getType(),constants, Opcode.Shl);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getShl(constants));
    }

    //获取异或常量表达式
    public Constant getConstantXor(Constant constant1,Constant constant2){
        Constant[] constants=new Constant[]{constant1,constant2};
        ConstantExprKey key=new ConstantExprKey(constants[0].getType(),constants, Opcode.Xor);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getXor(constants));
    }

    //获取按位取反整型表达式
    public Constant getConstantNot(Constant constant){
        Constant[] constants=new Constant[]{constant};
        ConstantExprKey key=new ConstantExprKey(constant.getType(),constants, Opcode.Not);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getNot(constants));
    }

    //获取取反整型表达式
    public Constant getConstantNeg(Constant constant){
        Constant[] constants=new Constant[]{constant};
        ConstantExprKey key=new ConstantExprKey(constant.getType(),constants, Opcode.Neg);
        return constantExprs.computeIfAbsent(key,k->ConstantExpr.getNeg(constants));
    }

    //获取唯一常量数组
    public ConstArray getConstArray(ArrayType type,Constant[] values){
        ArrayKey key=new ArrayKey(type,values);
        return constArrays.computeIfAbsent(key,k->ConstArray.get(type,values));
    }

    //获取唯一整型常量
    public ConstantInt getConstInt(int bitNum,int value){
        ConstantIntKey key=new ConstantIntKey(bitNum,value);
        return switch (bitNum) {
            case 1->switch (value){
                case 1->int1True;
                case 0->int1False;
                default -> throw new IllegalArgumentException("布尔值只有1和0");
            };
            case 32 -> constInts.computeIfAbsent(key, k -> ConstantInt.get(int32, value));
            default -> throw new IllegalArgumentException("不能创造位数为" + bitNum + "的整数");
        };
    }

    //获取唯一浮点常量
    public ConstantFloat getConstFloat(int bitNum,float value){
        return constFloats.computeIfAbsent(value,v->ConstantFloat.get(float32, v));
    }

    //获取唯一数组类型ArrayType
    public ArrayType getArrayType(LLVMType type,int elementNum) {
        ArrayTypeKey key=new ArrayTypeKey(type,elementNum);
        return arrayTypes.computeIfAbsent(key,k->ArrayType.get(type,elementNum));
    }

    //获取唯一FunctionType的方法
    public FunctionType getFunctionType(LLVMType returnType,SmallVector<LLVMType> vector,int canChange) {
        LLVMType[] llvmTypes=new LLVMType[vector.getSize()];
        for(int i=0;i<llvmTypes.length;i++){
            llvmTypes[i]=vector.getElement(i);
        }
        FunctionTypeKey key=new FunctionTypeKey(returnType,llvmTypes, canChange == 1);
        return functionType.computeIfAbsent(key, k ->
                FunctionType.get(returnType, vector, canChange));
    }

    //获取唯一PointerType的方法
    public PointerType getPointerType(LLVMType type) {
        return pointerTypes.computeIfAbsent(type, k->PointerType.get(type));
    }


    //维护函数类型唯一的键类
    public static class FunctionTypeKey{
        final LLVMType returnType;
        final LLVMType[] params;
        final boolean isVarArg;
        private int hash = 0;

        FunctionTypeKey(LLVMType returnType,LLVMType[] params, boolean isVarArg) {
            this.returnType = returnType;
            this.params =  params;
            this.isVarArg = isVarArg;
        }

        @Override
        public boolean equals(Object obj){
            if(this == obj)
                return true;
            if(obj==null||obj.getClass()!=this.getClass())
                return false;
            FunctionTypeKey key = (FunctionTypeKey) obj;
            if(isVarArg!=key.isVarArg)
                return false;
            if(returnType!=key.returnType)
                return false;
            if(params.length!=key.params.length)
                return false;
            for(int i=0;i<params.length;i++){
                if(params[i]!=key.params[i])
                    return false;
            }
            return true;
        }
        @Override
        public int hashCode() {
            if (hash == 0) {
                int result=returnType.hashCode();
                result =(result<<5)-result+(isVarArg?1:0);
                for (LLVMType param : params) {
                    result = (result << 5) - result + param.hashCode();
                }
                hash = result;
            }
            return hash;
        }
    }
    //维护数组唯一的类
    public static class ArrayKey{
        final LLVMType elementType;
        final Value[] values;
        private int hash = 0;
        private ArrayKey(LLVMType elementType, Value[] values) {
            this.elementType = elementType;
            this.values = values;
        }

        @Override
        public boolean equals(Object obj) {
            if(this == obj)
                return true;
            if(obj==null||obj.getClass()!=this.getClass())
                return false;
            ArrayKey arrayType = (ArrayKey) obj;
            if(elementType!=arrayType.elementType)
                return false;
            if(values.length!=arrayType.values.length)
                return false;
            for(int i=0;i<values.length;i++){
                if(values[i]!=arrayType.values[i])
                    return false;
            }
            return true;
        }

        @Override
        public int hashCode() {
            if (hash == 0) {
                int result=elementType.hashCode();
                for (Value index : values) {
                    result = (result<<5)-result + System.identityHashCode(index);
                }
                hash = result;
            }
            return hash;
        }
    }
    public static class ArrayTypeKey{
        private final LLVMType arrayType;
        private final int elementNum;
        private int hash = 0;
        ArrayTypeKey(LLVMType arrayType, int elementNum) {
            this.arrayType = arrayType;
            this.elementNum = elementNum;
        }

        @Override
        public int hashCode() {
            if(hash == 0) {
                int result=arrayType.hashCode();
                result+=(result<<5)-result+elementNum;
                hash = result;
            }
            return hash;
        }

        @Override
        public boolean equals(Object obj) {
            if(this == obj)
                return true;
            if(obj==null||obj.getClass()!=this.getClass())
                return false;
            ArrayTypeKey arrayTypeKey = (ArrayTypeKey) obj;
            return elementNum == arrayTypeKey.elementNum&&arrayType==arrayTypeKey.arrayType;
        }
    }
    public static class ConstantIntKey{
        private final int bitNum;
        private final int value;
        private int hash = 0;
        public ConstantIntKey(int bitNum, int value) {
            this.bitNum = bitNum;
            this.value = value;
        }

        @Override
        public boolean equals(Object obj) {
            if(this == obj)
                return true;
            if(obj==null||obj.getClass()!=this.getClass())
                return false;
            ConstantIntKey constantIntKey = (ConstantIntKey) obj;
            return value == constantIntKey.value&&constantIntKey.bitNum==bitNum;
        }

        @Override
        public int hashCode() {
            if(hash == 0) {
                hash= Objects.hash(bitNum,value);
            }
            return hash;
        }
    }
    public static class ConstantExprKey{
        private final LLVMType returnType;
        private final Value[] values;
        private final int valueType;
        private int hash = 0;
        ConstantExprKey(LLVMType returnType, Value[] values,int valueType) {
            this.returnType = returnType;
            this.values = values;
            this.valueType = valueType;
        }

        @Override
        public int hashCode() {
            if(hash == 0) {
                int result=returnType.hashCode()+(valueType<<5)-valueType;
                for(Value v:values)
                    result=(result<<5)-result+System.identityHashCode(v);
                hash = result;
            }
            return hash;
        }

        @Override
        public boolean equals(Object obj) {
            if(this == obj)
                return true;
            if(obj==null||obj.getClass()!=this.getClass())
                return false;
            ConstantExprKey constantExprKey = (ConstantExprKey) obj;
            if(!(returnType==constantExprKey.returnType&&valueType==constantExprKey.valueType&&values.length==constantExprKey.values.length))
                return false;
            for(int i=0;i<values.length;i++){
                if(values[i]!=constantExprKey.values[i])
                    return false;
            }
            return true;
        }
    }
}

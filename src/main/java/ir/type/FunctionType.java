package ir.type;

import ir.SmallVector;
import ir.identity.LLVMTypesEN;
import tool.MyFunctionInterface;

public class FunctionType extends LLVMType {
    //第一个元素代表返回值类型，后续则是参数的类型
    //防止重复创建同样信息的FunctionType
    //canChange参数表示函数是否可变
    private FunctionType(LLVMType result, SmallVector<LLVMType> vector, int canChange) {
        super(result.getLlvmContext(), LLVMTypesEN.FunctionTyType);
        if(!isValidReturnType(result))
            throw new IllegalArgumentException("函数返回值类型不合法");
        setSubClassData(canChange);
        LLVMType[] paramsArray=new LLVMType[vector.getSize()+1];
        paramsArray[0]=result;
        for(int i=0,len= vector.getSize();i<len;i++){
            LLVMType tmp=vector.getElement(i);
            if(!isValidArgumentType(tmp))
                throw new IllegalArgumentException("函数参数类型不合法");
            paramsArray[i+1]=tmp;
        }
        containedTypes=paramsArray;
        numberContainedTypes=paramsArray.length;
    }

    public static FunctionType get(LLVMType type,SmallVector<LLVMType> vector, int canChange) {
        return new FunctionType(type, vector, canChange);
    }

    //操作形参类型列表
    public void operateArgument(MyFunctionInterface.Processor<LLVMType> processor) {
        LLVMType[] paramsArray=(LLVMType[]) containedTypes;
        for(int i=1;i<paramsArray.length;i++){
            processor.process(paramsArray[i],i-1);
        }
    }

    //判断函数参数是否合法
    public boolean isValidArgumentType(LLVMType argument) {
        return argument.isFirstClassType();
    }

    //判断函数返回值是否合法
    public boolean isValidReturnType(LLVMType returnType){
        return !returnType.isLabel()&&!returnType.isFunctionTyType();
    }

    //返回参数各数
    public int getNumParams(){
        return numberContainedTypes - 1;
    }

    //获取返回值或者指定参数
    public LLVMType getParam(int i){
        return ((LLVMType[])containedTypes)[i];
    }

    public LLVMType getReturnType(){
        return ((LLVMType[])containedTypes)[0];
    }

    @Override
    public String printInform() {
        LLVMType[] allTy=getAllType();
        StringBuilder arg=new StringBuilder();
        for(int i=1,len=allTy.length;i<len;i++){
            arg.append(allTy[i].printInform());
            if(i!=len-1)
                arg.append(", ");
        }
        return allTy[0].printInform()+"("+ arg +")";
    }
}

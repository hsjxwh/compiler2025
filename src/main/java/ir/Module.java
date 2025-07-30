package ir;

import ir.value.constant.GlobalVariable;
import ir.value.function.Function;
import ir.value.Value;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;

public class Module {
    LLVMContext context;
    //存放全局变量和函数
    LinkedHashMap<String,Value> globalValue=new LinkedHashMap<>();
    LinkedHashMap<String,Function> functions=new LinkedHashMap<>();
    //全局变量和函数的声明顺序
    ArrayList<Value> globalValuesOrder=new ArrayList<>();
    ArrayList<Function> functionsOrder=new ArrayList<>();
    //文件中用到的库函数
    HashSet<String> libFunctions=new HashSet<>();
    Function head;
    Function mainFunction;
    GlobalVariable globalVariable;
    String moduleID;
    //模块的名字和对应的上下文
    public Module(String moduleID, LLVMContext context){
        this.moduleID = moduleID;
        this.context = context;
    }

    public Value getGlobalValue(String name){
        return globalValue.get(name);
    }

    public void addGlobalVariable(String name,Value gv){
        if(globalValue.containsKey(name))
            throw new IllegalArgumentException("全局标识符"+name+"已定义");
        globalValue.put(name,gv);
        globalValuesOrder.add(gv);
    }

    public void addBeforeAddGlobalVariable(String name,GlobalVariable gv,GlobalVariable des){
        if(globalValue.containsKey(name))
            throw new IllegalArgumentException("全局标识符"+name+"已定义");
        globalValue.put(name,gv);
        globalValuesOrder.add(globalValuesOrder.indexOf(des),gv);
    }

    public void removeGlobalVariable(String name){
        Value temp=globalValue.get(name);
        globalValue.remove(name);
        globalValuesOrder.remove(temp);
    }

//    //创建函数的方法,并获取返函数的指针
//    public FunctionCallee getOrInsertFunction(String name, FunctionType functionType, boolean isLibFunction) {
//        Function v=getFunction(name);
//        if(v==null){
//            v=Function.create(functionType, Linkage.ExternalLinkage,name,isLibFunction);
//            functions.put(name,v);
//            functionsOrder.add(v);
//        }
//        return new FunctionCallee(functionType,v);
//    }

    public void addFunction(String functionName, Function function){
        if(functions.containsKey(functionName))
            throw new IllegalArgumentException("函数"+functionName+"已定义");
        functionsOrder.add(function);
        functions.put(functionName,function);
    }

    public void removeFunction(String functionName){
        Function v=functions.get(functionName);
        functions.remove(functionName);
        globalValuesOrder.remove(v);
    }

    public Value getGlobalVariable(String name){
        return globalValue.get(name);
    }

    public Function getFunction(String name){
        return functions.get(name);
    }

    public LLVMContext getContext() {
        return context;
    }

    public HashMap<String, Value> getGlobalValue() {
        return globalValue;
    }

    public String getModuleID() {
        return moduleID;
    }

    public ArrayList<Value> getGlobalValuesOrder() {
        return globalValuesOrder;
    }

    public GlobalVariable getGlobalVariable() {
        return globalVariable;
    }

    public Function getMainFunction() {
        return mainFunction;
    }

    public ArrayList<Function> getFunctionsOrder() {
        return functionsOrder;
    }

    public void setMainFunction(Function mainFunction) {
        this.mainFunction = mainFunction;
    }

    public HashSet<String> getLibFunctions() {
        return libFunctions;
    }

    //添加使用的库函数名称
    public void addLibFunction(String libFunction){
        libFunctions.add(libFunction);
    }

    public void printInform(){
        System.out.println("=== Module Output ===");
        System.out.println(";moduleID:"+moduleID);
        for(Value value:globalValuesOrder){
            value.printInform();
        }
        for(Function function:functionsOrder){
            if(!function.isLibFunction())
                function.printInform();
        }
    }

}

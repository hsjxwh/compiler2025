package table;

import antlr.generate.CompilerParser;

import java.util.ArrayList;
import java.util.HashMap;

public class FunctionTb {
    //返回值类型
    Ident returnVar;
    //函数名
    String name;
    //函数参数
    ArrayList<Ident> params;
    //若参数是常量，是否可编译时求值，默认是
    boolean canCalculate=true;
    //函数语句块中有分支
    boolean hasIf=false;
    //函数的形参是否可变
    boolean canChangeParam=false;
    //当前函数作用域
    Scope scope;
//    //本文件中遇到的可编译时求值的参数和对应的结果
//    HashMap<ArrayList<Ident>,Ident> finalRes=new HashMap<>();
//    //本文件中可编译时求值的无参常量函数
//    Ident finalResNoParams=null;
    //叶子函数
    boolean isLeaf=true;
    //本文件中此函数的语法树
    CompilerParser.BlockContext block;
    //给块命名
    int count=0;

    public FunctionTb(Scope scope, Ident returnVar, ArrayList<Ident> params, String name) {
        this.returnVar = returnVar;
        this.params = params;
        this.name = name;
        this.scope=scope;
    }

    public FunctionTb(Scope scope, Ident returnVar, ArrayList<Ident> params, String name, boolean canCalculate) {
        this.returnVar = returnVar;
        this.params = params;
        this.name = name;
        this.scope=scope;
        this.canCalculate=canCalculate;
    }

    public FunctionTb(Scope scope, String name, Ident returnVar) {
        this.scope=scope;
        this.name = name;
        this.returnVar = returnVar;
    }

    public FunctionTb(Scope scope, String name, Ident returnVar, boolean canCalculate) {
        this.scope=scope;
        this.name = name;
        this.returnVar = returnVar;
        this.canCalculate=canCalculate;
    }

    //往本函数模块添加局部变量
    public void addVar(Ident var){
        params.add(var);
    }
    //往本函数模块添加局部常量
    public void addFinalVar(String name,Ident var){
        scope.getVars().put(name,var);
    }

//    public void addFinalRes(Ident res,ArrayList<Ident> params){
//        finalRes.put(params,res);
//    }

    /*
        get,set方法
    */

    public boolean isCanChangeParam() {
        return canChangeParam;
    }

    public void setCanChangeParam(boolean canChangeParam) {
        this.canChangeParam = canChangeParam;
    }

    public boolean isHasIf() {
        return hasIf;
    }

    public void setHasIf(boolean hasIf) {
        this.hasIf = hasIf;
    }

    //获取返回值
    public Ident getReturnVar() {
        return returnVar;
    }

//    public Ident getFinalResNoParams() {
//        return finalResNoParams;
//    }
//
//    public void setFinalResNoParams(Ident finalResNoParams) {
//        this.finalResNoParams = finalResNoParams;
//    }

//    public void addFinalRes(ArrayList<Ident> realParams, Ident res){
//        finalRes.put(realParams,res);
//    }
//
//    public HashMap<ArrayList<Ident>, Ident> getFinalRes() {
//        return finalRes;
//    }
//
//    public void setFinalRes(HashMap<ArrayList<Ident>, Ident> finalRes) {
//        this.finalRes = finalRes;
//    }

    public CompilerParser.BlockContext getBlock() {
        return block;
    }

    public void setBlock(CompilerParser.BlockContext block) {
        this.block = block;
    }

    public Scope getScope() {
        return scope;
    }

    public void setReturnVar(Ident returnVar) {
        this.returnVar = returnVar;
    }

    public ArrayList< Ident> getParams() {
        return params;
    }

    public void setParams(ArrayList<Ident> params) {
        this.params = params;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public HashMap<String, Ident> getPartialVar() {
        return scope.getVars();
    }

    public HashMap<String, Ident> getPartialFinalVar() {
        return scope.getFinalVars();
    }

    public boolean isCanCalculate() {
        return canCalculate;
    }

    public void setCanCalculate(boolean canCalculate) {
        this.canCalculate = canCalculate;
    }

    public boolean isLeaf() {
        return isLeaf;
    }

    public void setLeaf(boolean leaf) {
        isLeaf = leaf;
    }

    public int getCount() {
        return count++;
    }
}

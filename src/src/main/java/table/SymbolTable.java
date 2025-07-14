package table;
import java.util.*;

//符号表类
public class SymbolTable {
    //函数
    private final HashMap<String, FunctionTb> functions=new HashMap<>();
    //语义分析用的栈
    Stack<Scope> scopes=new Stack<>();
    public SymbolTable(){
        //最外层的整个文件作用域，再无父作用域
        scopes.push(new Scope(null,"global"));
        globalVars=scopes.get(0).getVars();
        globalFinalVars=scopes.get(0).getFinalVars();
    }
    LinkedHashMap<String,Ident> globalVars;
    LinkedHashMap<String,Ident> globalFinalVars;
    public int getScopeCount(){
        return scopes.size();
    }
    static HashSet<String> set=new HashSet<>();
    static {
        set.add("starttime");
        set.add("stoptime");
        set.add("getint");
        set.add("getch");
        set.add("getarray");
        set.add("_sysy_starttime");
        set.add("_sysy_stoptime");
        set.add("before_main");
        set.add("after_main");
        set.add("putf");
        set.add("putint");
        set.add("putarray");
        set.add("putch");
    }
    //获取栈顶作用域
    public Scope getScope() {
        return scopes.peek();
    }
    //出栈，保留最外层
    public void removeScope() {
        if(scopes.size()>1)
            scopes.pop();
    }
    //入栈
    public void enterScope(Scope scope) {
        scopes.push(scope);
    }
    //添加函数
    public void addFunction(String funcName, FunctionTb fun){
        functions.put(funcName,fun);
    }

    //给当前作用域添加常量
    public void addFinalVar(String varName,Ident var){
        if(searchFinalIdent(varName)==null&&searchVar(varName)==null){
            scopes.peek().addFinalVar(varName,var);
            if(scopes.size()==1)
                var.setIsGlobal();
        }
        else
            throw new IllegalArgumentException(varName+"已定义");
    }

    //给当前作用域添加变量
    public void addVar(String varName,Ident var){
        if(searchVar(varName)==null&&searchFinalIdent(varName)==null){
            scopes.peek().addVar(varName,var);
            if(scopes.size()==1)
                var.setIsGlobal();
        }
        else
            throw new IllegalArgumentException(varName+"已定义");
    }

    //寻找常量
    public Ident searchFinalIdent(String varName) {
        if(getScope().getFinalVars().containsKey(varName))
            return getScope().getFinalVars().get(varName);
        return null;
    }
    //寻找变量
    public Ident searchVar(String varName) {
        if(getScope().getVars().containsKey(varName))
            return getScope().getVars().get(varName);
        return null;
    }

    //返回一个最近匹配的标识符
    public Ident searchVariable(String varName) {
        for(int i=scopes.size()-1;i>=0;i--){
            if(scopes.get(i).getVars().containsKey(varName))
                return scopes.get(i).getVars().get(varName);
            if(scopes.get(i).getFinalVars().containsKey(varName))
                return scopes.get(i).getFinalVars().get(varName);
        }
        return null;
    }

    public Scope getGlobalScope(){
        return scopes.get(0);
    }

    //获取函数信息
    public FunctionTb getFunction(String funcName){
        return functions.get(funcName);
    }

    //获取函数模块的常量/变量哈希表
    public HashMap<String,Ident> getFunctionVars(String funcName) {
        if(!functions.containsKey(funcName))
            throw new IllegalArgumentException("函数"+funcName+"未定义");
        return functions.get(funcName).getPartialVar();
    }

    //获取函数实参列表
    public ArrayList<Ident> getFunctionParams(String funcName) {
        if(!functions.containsKey(funcName))
            throw new IllegalArgumentException("函数"+funcName+"未定义");
        return functions.get(funcName).getParams();
    }

    //获取函数的返回值
    public Ident getFunctionReturn(String funcName) {
        if(!functions.containsKey(funcName))
            throw new IllegalArgumentException("函数"+funcName+"未定义");
        return functions.get(funcName).getReturnVar();
    }

    @Override
    public String toString() {
        for(FunctionTb fun:functions.values()){
            if(set.contains(fun.getName()))
                continue;
            System.out.println(fun.getName());
            System.out.print("return ident:");
            Ident returnVar=fun.getReturnVar();
            System.out.println(returnVar.getType()+",value:"+returnVar.getValue());
            if(!fun.getPartialFinalVar().isEmpty())
                System.out.println("局部常量");
            for(Map.Entry<String,Ident> entry:fun.getPartialFinalVar().entrySet()){
                Ident var=entry.getValue();
                System.out.println(var.getName()+":"+var.getType()+",isArray:"+var.isArray());
            }
            if (!fun.getPartialVar().isEmpty())
                System.out.println("局部变量");
            for(Map.Entry<String,Ident> entry:fun.getPartialVar().entrySet()){
                System.out.println(entry.getValue().toString());
            }
        }
        System.out.println("全局变量:");
        for(Map.Entry<String,Ident> entry:globalVars.entrySet()){
            Ident var=entry.getValue();
            System.out.println(var.getName()+":"+var.getType()+",isArray:"+var.isArray());
        }
        System.out.println("全局常量:");
        for(Map.Entry<String,Ident> entry:globalFinalVars.entrySet()){
            Ident var=entry.getValue();
            System.out.println(var.getName()+":"+var.getType()+",value:"+var.getValue()+",isArray:"+var.isArray());
        }
        return "";
    }

    public boolean isIdentGlobal(){
        return scopes.size()==1;
    }

    public int getDepth(){
        return scopes.size();
    }

    public LinkedHashMap<String, Ident> getGlobalFinalVar() {
        return globalFinalVars;
    }

    public LinkedHashMap<String, Ident> getGlobalVars() {
        return globalVars;
    }

    public HashMap<String, FunctionTb> getFunction() {
        return functions;
    }
}

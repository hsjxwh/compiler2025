package table;

import java.util.ArrayList;
import java.util.LinkedHashMap;

//作用域类，需要注意它和基本块是不一样的概念
public class Scope {
    //常量
    private final LinkedHashMap<String, Ident> finalVars=new LinkedHashMap<>();
    //变量
    private final LinkedHashMap<String,Ident> vars=new LinkedHashMap<>();
    //此作用域嵌套的作用域们
    private final ArrayList<Scope> scopes=new ArrayList<>();
    //直接嵌套此作用域的作用域
    private final Scope parent;
    //作用域的名字，每个作用域不相同
    String name;
    int ifCount;
    int whileCount;

    public Scope(Scope parent,String name) {
        this.parent = parent;
        this.name = name;
    }

    //添加常量
    public void addFinalVar(String name,Ident ident) {
        finalVars.put(name, ident);
    }

    //添加变量
    public void addVar(String name,Ident ident) {
        vars.put(name, ident);
    }

    //获取直接嵌套的指定作用域的作用域
    public Scope getScope(int index) {
        return scopes.get(index);
    }

    //添加当前作用域嵌套的子作用域
    public void addScope(Scope scope) {
        scopes.add(scope);
    }

    //获取指定最近的最近标识符
    public Ident getIdent(String name) {
        Scope tmp=this;
        while((!tmp.finalVars.containsKey(name)&&!tmp.vars.containsKey(name))&&tmp.getParent()!=null) {
            tmp=tmp.getParent();
        }
        return tmp.finalVars.get(name)==null?tmp.vars.get(name):tmp.finalVars.get(name);
    }

    //获取当前作用域的ident
    public Ident getCurrentScopeIdent(String name) {
        return finalVars.get(name)==null?vars.get(name):finalVars.get(name);
    }

    //检查该作用域是否定义过此变量
    public boolean containsName(String name) {
        return finalVars.containsKey(name)||vars.containsKey(name);
    }

    //移除变量名对应的作用域关系
    public void removeFromMap(String name) {
        if(finalVars.containsKey(name)) {
            finalVars.remove(name);
        }
        else if(vars.containsKey(name)) {
            vars.remove(name);
        }
        else
            throw new IllegalArgumentException("在作用域中没有这个变量/常量");
    }

    public void addIfCount() {
        ifCount++;
    }

    public void addWhileCount() {
        whileCount++;
    }


    /*
        get,set方法
    */
    public Scope getParent() {
        return parent;
    }

    public LinkedHashMap<String, Ident> getFinalVars() {
        return finalVars;
    }

    public LinkedHashMap<String, Ident> getVars() {
        return vars;
    }

    public ArrayList<Scope> getScopes() {
        return scopes;
    }

    public String getName() {
        return name;
    }

    public int getIfCount() {
        return ifCount;
    }

    public void setIfCount(int ifCount) {
        this.ifCount = ifCount;
    }

    public int getWhileCount() {
        return whileCount;
    }

    public void setWhileCount(int whileCount) {
        this.whileCount = whileCount;
    }
}

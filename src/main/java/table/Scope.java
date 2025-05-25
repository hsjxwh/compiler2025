package table;

import java.util.HashMap;

public class Scope {
    //常量
    private final HashMap<String, Ident> finalVars=new HashMap<>();
    //变量
    private final HashMap<String,Ident> vars=new HashMap<>();
    //此作用域嵌套的作用域们
    private final HashMap<String,Scope> scopes=new HashMap<>();
    //直接嵌套此作用域的作用域
    private Scope parent;
    //作用域的名字，每个作用域不相同
    String name;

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
    public Scope getScope(String name) {
        return scopes.get(name);
    }

    //添加当前作用域嵌套的子作用域
    public void addScope(String name,Scope scope) {
        scopes.put(name,scope);
    }

    //获取指定最近的最近标识符
    public Ident getIdent(String name) {
        Scope tmp=this;
        while((!tmp.finalVars.containsKey(name)||!tmp.vars.containsKey(name))&&tmp.getParent()!=null) {
            tmp=tmp.getParent();
        }
        return finalVars.get(name)==null?vars.get(name):finalVars.get(name);
    }


    /*
        get,set方法
    */
    public Scope getParent() {
        return parent;
    }

    public HashMap<String, Ident> getFinalVars() {
        return finalVars;
    }

    public HashMap<String, Ident> getVars() {
        return vars;
    }

    public HashMap<String, Scope> getScopes() {
        return scopes;
    }

    public String getName() {
        return name;
    }
}

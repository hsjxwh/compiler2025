
import generate.CompilerBaseVisitor;
import generate.CompilerParser;
import ir.value.constant.Constant;
import ir.value.constant.ConstantExpr;
import tool.Tool;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.TerminalNode;
import table.*;
import java.util.ArrayList;
import java.util.List;

//此类用于语义分析,需要用到自写工具类Tool中的静态方法,Ident为自定义的节点，可以表示标识符信息，也可以表示数字常量信息
public class SemanticAnalysis extends CompilerBaseVisitor<Ident> {
    SymbolTable symbolTable;
    public String funcName=null;
    //已经初始化的元素个数
    int initialSize=0;
    private void addScope(Scope parent){
        Scope scope=new Scope(parent,"scope"+symbolTable.getFunction(funcName).getCount());
        parent.addScope(scope);
        symbolTable.enterScope(scope);
    }
    private void removeScope(){
        symbolTable.removeScope();
    }
    public SemanticAnalysis(SymbolTable symbolTable) {
        this.symbolTable=symbolTable;
        Scope topScope=symbolTable.getScope();
        Ident voidIdent=new Ident("void");
        //将sys库函数的函数信息注入到符号表中
        //getint
        symbolTable.addFunction("getint",new FunctionTb(new Scope(topScope,"getint"),"getint",new Ident("int"),false));
        //getch
        symbolTable.addFunction("getch",new FunctionTb(new Scope(topScope,"getch"),"getch",new Ident("int"),false));
        //getfloat
        symbolTable.addFunction("getfloat",new FunctionTb(new Scope(topScope,"getfloat"),"getfloat",new Ident("float"),false));
        //getfarray
        ArrayList<Ident> params=new ArrayList<>();
        ArrayList<Integer> dimension=new ArrayList<>();
        dimension.add(0);
        params.add(new Ident(true,false,"float","a",dimension));
        symbolTable.addFunction("getfarray",new FunctionTb(new Scope(topScope,"getfarray"),new Ident("int"),params,"getfarray",false));
        //getarray
        params=new ArrayList<>();
        dimension=new ArrayList<>();
        dimension.add(0);
        params.add(new Ident(true,false,"int","a",dimension));
        symbolTable.addFunction("getarray",new FunctionTb(new Scope(topScope,"getarray"),new Ident("int"),params,"getarray",false));
        //putint
        params=new ArrayList<>();
        params.add(new Ident("int","a",false));
        symbolTable.addFunction("putint",new FunctionTb(new Scope(topScope,"putint"),voidIdent,params,"putint",false));
        //putch
        params=new ArrayList<>();
        params.add(new Ident("int","a",false));
        symbolTable.addFunction("putch",new FunctionTb(new Scope(topScope,"putch"),voidIdent,params,"putch",false));
        //putfloat
        params=new ArrayList<>();
        params.add(new Ident("float","a",false));
        symbolTable.addFunction("putfloat",new FunctionTb(new Scope(topScope,"putfloat"),voidIdent,params,"putfloat",false));
        //putarray
        params=new ArrayList<>();
        params.add(new Ident("int","n",false));
        dimension=new ArrayList<>();
        dimension.add(0);
        params.add(new Ident(true,false,"int","a",dimension));
        symbolTable.addFunction("putarray",new FunctionTb(new Scope(topScope,"putarray"),voidIdent,params,"putarray",false));
        //putfarray
        params=new ArrayList<>();
        params.add(new Ident("int","n",false));
        dimension=new ArrayList<>();
        dimension.add(0);
        params.add(new Ident(true,false,"float","a",dimension));
        symbolTable.addFunction("putfarray",new FunctionTb(new Scope(topScope,"putfarray"),voidIdent,params,"putfarray",false));
        //putf
        FunctionTb func=new FunctionTb(new Scope(topScope,"putf"),"putf",voidIdent,false);
        func.setCanChangeParam(true);
        symbolTable.addFunction("putf",func);
        //starttime
        func=new FunctionTb(new Scope(topScope,"starttime"),"starttime",voidIdent,false);
        symbolTable.addFunction("starttime",func);
        //stoptime
        func=new FunctionTb(new Scope(topScope,"stoptime"),"stoptime",voidIdent,false);
        symbolTable.addFunction("stoptime",func);
//        //_sysy_starttime
//        params=new ArrayList<>();
//        params.add(new Ident("int","lineno",false));
//        symbolTable.addFunction("_sysy_starttime",new FunctionTb(new Scope(topScope,"_sysy_starttime"),voidIdent,params,"_sysy_starttime",false));
//        //_sysy_stoptime
//        params=new ArrayList<>();
//        params.add(new Ident("int","lineno",false));
//        symbolTable.addFunction("_sysy_stoptime",new FunctionTb(new Scope(topScope,"_sysy_stoptime"),voidIdent,params,"_sysy_stoptime",false));
//        //before_main
//        symbolTable.addFunction("before_main",new FunctionTb(new Scope(topScope,"before_main"),"before_main",voidIdent,false));
//        //after_main
//        symbolTable.addFunction("after_main",new FunctionTb(new Scope(topScope,"after_main"),"after_main",voidIdent,false));
    }
    int layer=1;
    //获取数组的维数列表，如arr[1][2]维数为1，2,当isFinal为真的时候，需要检查数组是否为常数
    private List<Integer> getDimensionList(List<? extends ParserRuleContext> contexts,boolean isFinal){
        List<Integer> dimensionList=new ArrayList<>();
        Ident n;
        if(contexts!=null){
            //遍历所有[]内的表达式Exp或者常量表达式ConstExp
            for(ParserRuleContext c:contexts){
                n=visit(c);
                //判断所给类型是否符合类型要求,是否不为空，符合则加入集合，不符合抛出异常
                if(isFinal&&!n.isFinal()&&symbolTable.getScopeCount()==1)//全局常量和变量定义的时候初值必须是常量或者变量表达式
                    throw new IllegalArgumentException("数组定义时/传参时，[]内仅支持常量");
                else if(!Tool.judgeType(n,"int"))
                    throw new IllegalArgumentException("数组定义/传参时，维数仅支持整数(即[]内数字)");
                else{
                    //不是常量暂不检查索引
                    if(!n.isFinal()){
                        dimensionList.add(-1);
                        continue;
                    }
                    if(Integer.parseInt(n.getValue())<0)
                        throw new IllegalArgumentException("数组定义/传参时，维数仅支持非负数字(即[]内数字)");
                    else
                        dimensionList.add(Integer.parseInt(n.getValue()));
                }
            }
        }
        return dimensionList;
    }

    /*获取右值，如果右值是数组，需要获取对应的真实维度索引列表realParams，
            如想要引用arr[1][2]的arr[0][1],realParams为{0，1}
            想要引用arr[1][2]的arr[0],realParams为{0}
      否则直接返回Ident v即可
     */
    public  Ident getRealVars(CompilerParser.LValContext ctx, Ident v){
        if(v.isArray()){
            v.setRealParams(getDimensionList(ctx.exp(),v.isFinal()));
        }
        return v;
    }

    //为避免加减法递归深度过高，可以把数字前是-的加起来，数字前是+的加起来，后来统一加减
    public Ident calculateAddSub(CompilerParser.AddSubContext ctx){
        Ident res,addV,subV;
        if(ctx.op.getText().equals("+")){
            addV=visit(ctx.r_value);
            subV=new Ident("int","0");
        }
        else {
            subV=visit(ctx.r_value);
            addV=new Ident("int","0");
        }
        CompilerParser.AddExpContext addExpContext=ctx.addExp();
        while(addExpContext!=null){
            if(addExpContext instanceof CompilerParser.AddSubContext){
                ctx=(CompilerParser.AddSubContext)addExpContext;
                if(ctx.op.getText().equals("+")){
                    addV=Tool.calculateTwoNum(visit(ctx.r_value),addV,"+");
                }
                else {
                    subV=Tool.calculateTwoNum(visit(ctx.r_value),subV,"+");
                }
                addExpContext=ctx.l_value;
            }
            else if(addExpContext instanceof CompilerParser.AddExpNoAddContext){
                addV=Tool.calculateTwoNum(visit(((CompilerParser.AddExpNoAddContext)addExpContext).mulExp()),addV,"+");
                addExpContext=null;
            }
        }
        res=Tool.calculateTwoNum(addV,subV,"-");
        return res;
    }

    //声明部分，对于左值是否有被定义过的检查，需注意局部常量/变量可以和全局常量/变量的标识符相等，没有定义过则加入对应的列表，否则抛出异常
    private void declLCheck(Ident ident){
        //标识符
        String id=ident.getName();
        //是否是常量
        boolean isFinal=ident.isFinal();
        //获取当前作用域
        Scope scope=symbolTable.getScope();
        //检查当前作用域是否定会一过此标识符，无则可以定义,需注意顶层变量/常量不能和函数同名
        if(scope.getFinalVars().containsKey(id)||scope.getVars().containsKey(id)||(symbolTable.getScopeCount()==1&&symbolTable.getFunction(id)!=null)){
            throw new IllegalArgumentException(id+"已定义");
        }
        else {
            //常量加进常量列表，否则加入变量列表
            if(isFinal){
                symbolTable.addFinalVar(ident.getName(),ident);
            }
            else {
                symbolTable.addVar(ident.getName(),ident);
            }
        }
    }

    //将赋值数组中的部分数组加入到被赋值数组的列表中
    public void addSubArrayToList(List<String> list,Ident ident){
        List<Integer> dimensionList=ident.getDimensionList();
        List<String> values=ident.getValues();
        List<Integer> realIndex=ident.getRealParams();
        int num=Tool.getGroupSize(dimensionList,realIndex.size()-1);
        int start=num*(realIndex.size()-1);
        for(int i=start;i<start+num;i++){
            list.add(values.get(i));
        }
    }

    //遍历数组在声明时候的赋值的方法
    /*当赋值类型为数组的时候，对ConstInitVal/InitVal进行展开并访问的方法，其中 level代表的是{}的维度
            level为0代表所处arr[]，当前位置被一个{}包裹，赋值为{1，2}形式，
            level为1代表所处arr[][]，当前位置连续被两个{}包裹的形式，即包裹着当前位置的{}外面还有一层{}把它包裹
            处于同一个{}的多个{}属于并列关系，每当一个{}外层有一个{}将它包围，那么它的维度（level）+1，其中最外层level为0
         */
    //遇到过扁平赋值的时候，init为真，开始初始化最内层的元素，而不是直接子元素
    public<T> void traversalDeclV(List<T> list, Ident ident, int level,boolean init){
        List<Integer> dimensionList=ident.getDimensionList();
        String zero=ident.getType().equals("int")?"0":"0.0f";
        //直接子元素的分组的数量
        int groupSize=dimensionList.get(level);
        //最内层数组的大小
        int innerGroupSize=dimensionList.get(dimensionList.size()-1);
        //当前维度元素的最内层数组的个数
        int innerGroupNum=Tool.getInnerGroupNum(dimensionList,level);
        int group=0;
        //已经初始化的最内层子元素的个数
        int innerGroup=0;
        //已初始化的直接子元素的个数
        int elementNum=0;
        //数组的数值
        List<String> v;
        if(ident.getValues()==null){
            ident.setValues(new ArrayList<>());
        }
        v=ident.getValues();
        for (T item : list) {
            if ((item instanceof CompilerParser.InitValContext context1&&context1.exp()!=null)|| (item instanceof CompilerParser.ConstInitValContext context2&&context2.constExp()!=null)) {
                if(!init){
                    innerGroup=elementNum*innerGroupNum;
                    group=innerGroup*innerGroupSize;
                    elementNum=0;
                    init=true;
                }
                Ident res = visit(item instanceof CompilerParser.InitValContext context?context.exp():((CompilerParser.ConstInitValContext)item).constExp());
                //常量只能用常量赋值
                if (ident.isFinal() && !res.isFinal())
                    throw new IllegalArgumentException("常量数组内赋值必须用常量");
                if (res.isArray()) {
                    if (res.getDimensionList().size() != res.getRealParams().size())
                        Tool.judgeIdentType(ident, res, 0, level);
                    int index = Tool.realParamsSize(res.getDimensionList(), res.getRealParams()),
                            length = Tool.getGroupSize(res.getDimensionList(), res.getRealParams().size() - 1) + index;
                    for (int j = index; j < length; j++) {
                        v.add(res.getValues().get(j));
                        group++;
                    }
                }
                else{
                    v.add(res.getValue());
                    group++;
                }
                if(group%innerGroupSize==0){
                    innerGroup++;
                }
            }
            else if (item instanceof CompilerParser.InitValContext || item instanceof CompilerParser.ConstInitValContext) {
                if(init){
                    while(group%innerGroupSize!=0){
                        v.add(zero);
                        group++;
                    }
                    group+=innerGroupSize;
                    innerGroup++;
                }
                else{
                    elementNum++;
                }
                if (item instanceof CompilerParser.InitValContext context)
                    visitInitVal(context, ident, level + 1,init);
                else
                    visitConstInitVal((CompilerParser.ConstInitValContext) item, ident, level + 1,init);
            }
        }
        if(group!=0){
            if(group%innerGroupSize!=0){
                while(group%innerGroupSize!=0){
                    v.add(zero);
                    group++;
                }
                innerGroup++;
            }
            int size;
            if(dimensionList.size()-2<=level){
                size=1;
            }
            else{
                size=innerGroupNum*groupSize;
            }
            while(innerGroup<size){
                for(int i=0;i<innerGroupSize;i++)
                    v.add(zero);
                innerGroup++;
            }
        }
        else{
            while(elementNum<groupSize){
                Tool.initialArray(ident,level);
                elementNum++;
            }
        }
    }

    //函数声明上下文访问入口
    @Override
    public Ident visitFuncDef(CompilerParser.FuncDefContext ctx) {
        funcName=ctx.IDENT().getText();
        String returnType=ctx.funcType().getText();
        //应当返回的类型
        Ident returnIdent=new Ident(returnType);
        //创建作用域
        Scope scope=new Scope(symbolTable.getScope(),funcName);
        //构造函数信息，存入其名字和返回值类型
        FunctionTb func=new FunctionTb(scope,funcName,returnIdent);
        //将函数作用域加入当前作用域栈
        symbolTable.enterScope(scope);
        //将此函数的信息存入符号表中
        symbolTable.addFunction(funcName,func);
        //查看此函数是否又参数，获取并存储
        if(ctx.funcFParams()!=null)
            visitFuncFParams(ctx.funcFParams(), func);
        visit(ctx.block());
        //将函数作用域退出当前作用栈
        symbolTable.removeScope();
        funcName=null;
        return null;
    }

    //访问函数形参列表的入口
    public Ident visitFuncFParams(CompilerParser.FuncFParamsContext ctx, FunctionTb functionTb) {
        ArrayList<Ident> funcParams=new ArrayList<>();
        List<CompilerParser.FuncFParamContext> list=ctx.funcFParam();
        for(int i=0,len=list.size();i<len;i++){
            Ident ident=visit(list.get(i));
            //将变量存入作用域
            symbolTable.addVar(ident.getName(),ident);
            //将变量存入参数列表
            funcParams.add(ident);
            ident.setArg(true);
            ident.setArgsIndex(i);
        }
        //存入函数的参数泪飙到函数信息中
        functionTb.setParams(funcParams);
        return null;
    }

    //常量都用这个方法来访问常量的声明上下文
    @Override
    public Ident visitConstDecl(CompilerParser.ConstDeclContext ctx) {
        //常量类型
        String type=ctx.bType().getText();
        List<CompilerParser.ConstDefContext> list=ctx.constDef();
        //遍历所有ConstDef子节点,遍历所有常量声明赋值上下文
        for(CompilerParser.ConstDefContext c:list){
            //检查左值是否已经定义过的变量，没有的话会自动加入对应的列表
            declLCheck(visitConstDef(c,type));
        }
        return null;
    }

    //此方法用于访问变量的声明上下文
    @Override
    public Ident visitVarDecl(CompilerParser.VarDeclContext ctx) {
        String type=ctx.bType().getText();
        List<CompilerParser.VarDefContext> list=ctx.varDef();
        //遍历所有变量声明上下文
        for(CompilerParser.VarDefContext c:list){
            //检查左值是否已经定义过的变量，没有的话会自动加入对应的列表
            declLCheck(visitVarDef(c,type));
        }
        return null;
    }

    //访问函数单个形参上下文的函数
    @Override
    public Ident visitFuncFParam(CompilerParser.FuncFParamContext ctx) {
        List<ParseTree> trees=ctx.children;
        boolean sure=true;
        Ident res;
        //统计“[”出现次数，因为数组形参的第一个[]不填数字
        int hasLBackNum=0;
        String name=ctx.IDENT().getText();
        String type=ctx.bType().getText();
        for(ParseTree node:trees){
            if(node instanceof TerminalNode){
                if(node.getText().equals("["))
                    hasLBackNum++;
            }
        }
        //单个值的变量
        if(hasLBackNum<=0){
            res=new Ident(type,name,false);
        }
        //数组类型
        else {
            List<CompilerParser.ExpContext> exps =ctx.exp();
            ArrayList<Integer> dimensionList=new ArrayList<>();
            dimensionList.add(0);//由于数组参数第一个[]内没有数组，填0待定，直到实参的传入才会确定
            for(CompilerParser.ExpContext e: exps){
                Ident ident=visit(e);
                String value=Tool.getIdentValue(ident);
                //当访问的表达式结果为空，代表里面的运算包含了变量，现在确认不了值，运行时才能确定，否则使用的都是常量
                if(!ident.isFinal()||value==null|| value.isEmpty()){
                    symbolTable.getFunction(funcName).setCanCalculate(false);
                    dimensionList.add(-1);
                    sure=false;
                    break;
                }
                //将常量加入列表
                else {
                    if(Integer.parseInt(value)<=0)
                        throw new IllegalArgumentException("形参维数需要大于0");
                    dimensionList.add(Integer.parseInt(value));
                }
            }
            /*
                如果sure是真，代表当前形参数组除了第一维之外，维数都是确定的，
                    此时需要当前维数列表传进去
             */
            if(sure){
                res=new Ident(true,false,type,name,dimensionList);
            }
            else {
                res=new Ident(type);
                res.setName(name);
            }
        }
        return res;
    }

    //访问常量的方法
    public Ident visitConstDef(CompilerParser.ConstDefContext ctx,String type) {
        //获取维数列表，如arr[2][3][4],所得的dimensionList为{2，3，4}
        List<Integer> dimensionList=getDimensionList(ctx.constExp(),true);
        //常量名
        String id=ctx.IDENT().getText();
        initialSize=0;
        //访问赋的值节点
        Ident ident= visitConstInitVal(ctx.constInitVal(),dimensionList,type,id);
        //没有足够的数组元素则补齐
        Tool.fillArray(ident,dimensionList,id,type);
        if(!ident.isFinal()||(!ident.isArray()&&(ident.getValue()==null||ident.getValue().isEmpty()))||(ident.isArray()&&(ident.getValues()==null|| ident.getValues().isEmpty())))
            throw  new IllegalArgumentException("常量赋值采用的只能是常量");
        if(ident.isUseBang())
            throw new IllegalArgumentException("!单目运算符只支持在条件表达式中使用");
        if(!dimensionList.isEmpty())
            ident.setArray(true);
        return ident;
    }

    //访问变量的方法
    public Ident visitVarDef(CompilerParser.VarDefContext ctx,String type) {
        //获取维数列表，如arr[2][3][4],所得的dimensionList为{2，3，4}
        List<Integer> dimensionList=getDimensionList(ctx.constExp(),true);
        //变量名
        String id=ctx.IDENT().getText();
        Ident ident=null;
        //如果有赋值,访问赋的值节点
        if(ctx.initVal()!=null){
            initialSize=0;
            ident= visitInitVal(ctx.initVal(),dimensionList,type,id);
            //没有足够的数组元素则补齐
            if(!ident.isAllZero())
                Tool.fillArray(ident,dimensionList,id,type);
        }
        else{
            ident=new Ident(type,dimensionList);
            if(symbolTable.getScopeCount()==1){
                ident.initialVar(dimensionList);
                ident.setAllZero(true);
            }
        }
        ident.setName(id);
        if(ident.isUseBang())
            throw new IllegalArgumentException("!单目运算符只支持在条件表达式中使用");
        if(!dimensionList.isEmpty()){
            ident.setArray(true);
        }
        return ident;
    }

    //访问constDef中的IDENT ('[' constExp ']')* '=' constInitVal中的constInitVal，根据第一个且唯一的constInitVal来判断接下来是数组还是单个值
    public Ident visitConstInitVal(CompilerParser.ConstInitValContext ctx,List<Integer> dimensionList,String type,String id){
        //单个数值
        if(ctx.constExp()!=null){
            //判断单个数值的类型和常量所需类型、结构是否匹配
            Ident ident=visit(ctx.constExp());
            return Tool.judgeSingleAssign(ident,true,type,id);
        }
        //数组类型
        else {
            //实例化一个对象存数组的标识符信息
            Ident ident=new Ident(true,true,type,id,dimensionList);
            //访问每一个ConstInitVal上下文
            List<CompilerParser.ConstInitValContext> list=ctx.constInitVal();
            if(list.isEmpty()){
                ident.setAllZero(true);
                if(Tool.getGroupSize(ident.getDimensionList(),-1)>100)
                    return null;
                ident.initialVar(dimensionList);
            }
            else
                visitConstInitVal(ctx,ident,0,false);
            return ident;
        }
    }

    //访问varDef的IDENT ('[' constExp ']')* '=' initVal分支中的initVal上下文
    public Ident visitInitVal(CompilerParser.InitValContext ctx,List<Integer> dimensionList,String type,String id) {
        //单个数值
        if(ctx.exp()!=null){
            //判断单个数值的类型和常量所需类型、结构是否匹配
            return Tool.judgeSingleAssign(visit(ctx.exp()),false,type,id);
        }
        //数组类型
        else {
            //实例化一个对象存数组的标识符信息
            Ident ident=new Ident(true,false,type,id,dimensionList);
            //访问每一个ConstInitVal上下文
            List<CompilerParser.InitValContext> list=ctx.initVal();
            if(list.isEmpty()){
                ident.setAllZero(true);
                if(Tool.getGroupSize(ident.getDimensionList(),-1)>100)
                    return ident;
                ident.initialVar(dimensionList);
            }
            else
               visitInitVal(ctx,ident,0,false);
            return ident;
        }
    }

    //访问常量所赋值上下文
    public Ident visitConstInitVal(CompilerParser.ConstInitValContext ctx,Ident ident,int level,boolean init){
        List<CompilerParser.ConstInitValContext> contexts=ctx.constInitVal();
        //当当前{}内内容为空时，系统会自动将其对应范围的所有值填充为0
        if(ctx.constExp()==null&&(contexts==null||contexts.isEmpty())){
            //当仅有一个{}时
            //int为真或者处于最后一维的时候，一次指初始化一个最内层数组
            if(init||level==ident.getDimensionList().size()-1){
                Tool.initialArray(ident,ident.getDimensionList().size()-2);
            }
            else
                Tool.initialArray(ident,level);
        }
        else
            traversalDeclV(contexts,ident,level,init);
        return null;
    }

    //访问变量所赋值上下文
    public Ident visitInitVal(CompilerParser.InitValContext ctx,Ident ident,int level,boolean init) {
        List<CompilerParser.InitValContext> contexts=ctx.initVal();
        //当当前{}内内容为空时，系统会自动将其对应范围的所有值填充为0
        if(ctx.exp()==null&&(contexts==null||contexts.isEmpty())){
            if(init){
                Tool.initialArray(ident,ident.getDimensionList().size()-2);
            }
            else
                Tool.initialArray(ident,level);
        }
        //遍历数组当前的所有上下文
        else
            traversalDeclV(contexts,ident,level,init);
        return null;
    }

    @Override
    public Ident visitBlock(CompilerParser.BlockContext ctx) {
        Ident res=null;
        for(CompilerParser.BlockItemContext context:ctx.blockItem()){
            res=visitBlockItem(context);
            if(funcName==null&&res.getValue()!=null&&!res.getValue().isEmpty())
                return res;
        }
        return null;
    }


    //g4文件中addExp规则的分支AddSub分支，代表此层是加减运算中的一种
    @Override
    public Ident visitAddSub(CompilerParser.AddSubContext ctx) {
        //防止递归层数过高，提前计算能计算的值
        return calculateAddSub(ctx);
    }

    //g4文件中addExp规则的分支AddExpNoAdd分支,代表此层不是加减运算
    @Override
    public Ident visitAddExpNoAdd(CompilerParser.AddExpNoAddContext ctx) {
        return visit(ctx.mulExp());
    }

    //g4文件中mulExp规则的MulDivExp分支，代表此层为乘除余运算中的一种
    @Override
    public Ident visitMulDivExp(CompilerParser.MulDivExpContext ctx) {
        //分别获取访问左右操作数的返回值
        Ident l_node =  visit(ctx.l_value);
        Ident r_node =  visit(ctx.r_value);
        return Tool.calculateTwoNum(l_node,r_node,ctx.op.getText());
    }

    //g4文件中mulExp规则的MulDivExp分支，代表此层不是乘除余运算中的一种
    @Override
    public Ident visitMulDivExpNoMulDiv(CompilerParser.MulDivExpNoMulDivContext ctx) {
        return visit(ctx.unaryExp());
    }

    //g4文件中的函数调用，即UnaryExp中的PrimaryE分支（primaryExp）的访问
    @Override
    public Ident visitPrimaryE(CompilerParser.PrimaryEContext ctx) {
        return visit(ctx.primaryExp());
    }

    //g4文件中的函数调用，即UnaryExp中的FunctionCall分支（IDENT '(' funcRParams? ')'）的访问
    @Override
    public Ident visitFunctionCall(CompilerParser.FunctionCallContext ctx) {
        String useFuncName=ctx.IDENT().getText();
        //在保存已定义函数及其返回值的列表funcType
        FunctionTb func=symbolTable.getFunction(useFuncName);
        if(func==null){
            throw new IllegalArgumentException("函数"+useFuncName+"未定义");
        }
        //递归不进行遍历，因为没有新增的符号表信息
        //由于调用了函数，因此要确定当前调用者的是否是叶子函数标志为假
        FunctionTb father=symbolTable.getFunction(funcName);
        if(father.isLeaf())
            father.setLeaf(false);
        if(funcName.equals(func.getName())){
            if(father.getParams()!=null)
                visitFuncRParams(ctx.funcRParams(),funcName);
            return symbolTable.getFunction(funcName).getReturnVar();
        }
        else {
            //有参数则获取完实参列表再获取返回值
            if(ctx.funcRParams()!=null)
                return visitFuncRParams(ctx.funcRParams(),useFuncName);
//                //否则根据函数是否是常量函数来决定返回什么
            else{
//                if(func.getFinalResNoParams()!=null)
//                    return func.getFinalResNoParams();
//                else
//                    return func.getReturnVar();
                return func.getReturnVar();
            }
        }
    }

    //常用算术运算中访问UnaryExp中的UnaryOperator分支（op=unaryOp unaryExp   ）的访问
    @Override
    public Ident visitUnaryOperator(CompilerParser.UnaryOperatorContext ctx) {
        return Tool.calculateOneNum(visit(ctx.unaryExp()),ctx.op.getText());
    }

    //访问primaryExp中的Inside分支（'(' exp ')'）
    @Override
    public Ident visitInside(CompilerParser.InsideContext ctx) {
        return visit(ctx.exp());
    }

    //访问primaryExp中的Var分支(lVal)
    @Override
    public Ident visitVar(CompilerParser.VarContext ctx) {
        return visit(ctx.lVal());
    }

    //g4文件中的实参FuncRParams上下文的访问
    public Ident visitFuncRParams(CompilerParser.FuncRParamsContext ctx,String useFuncName) {
        //实参上下文列表
        List<CompilerParser.ExpContext> rList=ctx.exp();
        //获取函数信息
        FunctionTb func=symbolTable.getFunction(useFuncName);
        //获取返回值标识符信息
        Ident res=func.getReturnVar();
//        //获取形参
//        ArrayList<Ident> funcParams=func.getParams();
//        //实参列表
//        ArrayList<Ident> paramList = null;
//        boolean canChangeParam=func.isCanChangeParam();
//        //是常量函数就做好在编译期运算的准备
//        if(!canChangeParam&&func.isCanCalculate()){
//            paramList=new ArrayList<>();
//            //创造一个临时作用域
//            symbolTable.enterScope(new Scope(symbolTable.getGlobalScope(),"tempCall"+useFuncName+layer++));
//        }
//        boolean canCalculate= func.isCanCalculate();
//        //由于sys只规定了初始值要类型相同（除float数组），且规定float和int可以隐式类型转换，因此如果是单个变量不用检查类型，但是如果是数组需要检查维数是否匹配
//        if(canCalculate){
//            int changArgsNum=0;
//            //根据实参和形参的列表大小来判断数量是否对应
//            if(!canChangeParam&&rList.size()!=funcParams.size()){
//                throw new IllegalArgumentException("函数"+useFuncName+"实参和形参数量不匹配");
//            }
//            for(int i=0;i<rList.size();i++){
//                Ident give=visit(rList.get(i));
//                Ident need = null;
//                //判断实参结构是否符合实参的要求
//                if(i<funcParams.size()){?
//                    need=funcParams.get(i);
//                    Tool.judgeIdentType(need,give,1,0);
//                }
//            /*
//                实参都是常数，且函数为常量函数,则编译时可以提前计算出值
//             */
//                //目前检测到的实参都是常数则执行
//                canCalculate &= give.isFinal();
//                if(canCalculate&&func.isCanCalculate()){
//                    Ident ident=new Ident(give,need==null?"arg"+changArgsNum++:need.getName());
//                    //将当前实参加入此临时作用域
//                    symbolTable.addVar(ident.getName(),ident);
//                    //记录实参列表
//                    paramList.add(ident);
//                }
//            }
//        }
//        //函数是常量函数，且参数都是常量，有返回值的时候计算,并将结果假如到符号表中
//        if(!canChangeParam&&func.isCanCalculate()&&canCalculate&&!res.getType().equals("void")){
//            //以前计算过就直接取值
//            if(Tool.getCompileGetReturn(func,paramList)!=null){
//                return Tool.getCompileGetReturn(func,paramList);
//            }
//            //没计算过就计算
//            else{
//                res=visitBlock(func.getBlock());
//                if(res!=null&&res.getValue()!=null&&!res.getValue().isEmpty())
//                    func.addFinalRes(paramList,res);
//            }
//        }
//        //退出当前临时作用域
//        if(!canChangeParam&&func.isCanCalculate()){
//            symbolTable.removeScope();
//        }
        return res;
    }

    //与运算上下文
    @Override
    public Ident visitLAnd(CompilerParser.LAndContext ctx) {
        Ident l_node=visit(ctx.l_value);
        Ident r_node=visit(ctx.r_value);
        return Tool.judgeRelExp(l_node,r_node,"&&");
    }

    @Override
    public Ident visitLAndNotAnd(CompilerParser.LAndNotAndContext ctx) {
        return visit(ctx.eqExp());
    }

    //或运算上下文
    public Ident visitLOr(CompilerParser.LOrContext ctx) {
        Ident l_node=visit(ctx.l_value);
        Ident r_node=visit(ctx.r_value);
        return Tool.judgeRelExp(l_node,r_node,"||");
    }

    @Override
    public Ident visitLOrNotOr(CompilerParser.LOrNotOrContext ctx) {
        return visit(ctx.lAndExp());
    }

    @Override
    public Ident visitEq(CompilerParser.EqContext ctx) {
        Ident l_node=visit(ctx.l_value);
        Ident r_node=visit(ctx.r_value);
        return Tool.judgeRelExp(l_node,r_node,ctx.op.getText());
    }

    @Override
    public Ident visitEqNotEq(CompilerParser.EqNotEqContext ctx) {
        return visit(ctx.relExp());
    }

    @Override
    public Ident visitRel(CompilerParser.RelContext ctx) {
        Ident l_node=visit(ctx.l_value);
        Ident r_node=visit(ctx.r_value);
        return Tool.judgeRelExp(l_node,r_node,ctx.op.getText());
    }

    @Override
    public Ident visitRelNotRel(CompilerParser.RelNotRelContext ctx) {
        return visit(ctx.addExp());
    }

    //运算中所用到的变量
    @Override
    public Ident visitLVal(CompilerParser.LValContext ctx) {
        //获取标识符
        String id=ctx.IDENT().getText();
        //当前仅有一个作用域说明在外层，则定义的时全局常量/变量
        if(symbolTable.getScopeCount()==1){
            //从全局变量/常量查看是否有要的变标识符，没有则抛出异常
            if(symbolTable.searchVar(id)!=null){
                throw new IllegalArgumentException("全局变量/常量在赋值中之只能使用全局常量");
            }
            else if(symbolTable.searchFinalIdent(id)!=null){
                Ident v=symbolTable.searchFinalIdent(id);
                //若ident是数组，需要做一定处理
                return getRealVars(ctx,v);
            }
            else
                throw new IllegalArgumentException("赋值所使用的标识符"+id+"未定义");
        }
        //否则可能为局部变量/常量的声明，或者局部、全局变量的赋值处，inConstDecl代表当前是否在局部常量的声明赋值阶段
        else{
            //当funcName不为空的时候，代表函数正在声明定义阶段，此时若使用了全局变量，则不能编译时求值
            if(funcName!=null){
                //当当前函数访问全局变量的时候，不能编译时求值
                if(symbolTable.getGlobalVars().containsKey(funcName)){
                    symbolTable.getFunction(funcName).setCanCalculate(false);
                }
            }
            //从全局变量/常量和局部变量/常量列表中查看是否有要的标识符，局部优先于全局，没有则抛出异常
            Ident ident=symbolTable.searchVariable(id);
            if(ident==null){
                throw new IllegalArgumentException("赋值所使用的标识符"+id+"未定义");
            }
            return getRealVars(ctx,ident);
        }
    }

    @Override
    public Ident visitAssign(CompilerParser.AssignContext ctx) {
        Ident ident=visit(ctx.lVal());
        Ident value=visit(ctx.exp());
        if(value.isUseBang())
            throw new IllegalArgumentException("!单目运算符只支持在条件表达式中使用");
        //检查赋值结构是否匹配
        Tool.judgeIdentType(ident,value,0, ident.getDimensionList().isEmpty() ?-1:ident.getDimensionList().size()-1);
        return null;
    }

    @Override
    public Ident visitIfElse(CompilerParser.IfElseContext ctx) {
        Scope parent=symbolTable.getScope();
        parent.addIfCount();
        if(funcName!=null){
            symbolTable.getFunction(funcName).setHasIf(true);
        }
        List<CompilerParser.StmtContext> list=ctx.stmt();
        for (CompilerParser.StmtContext stmt : list) {
            visit(stmt);
        }
        return null;
    }

    @Override
    public Ident visitWhile(CompilerParser.WhileContext ctx) {
        Scope parent=symbolTable.getScope();
        parent.addWhileCount();
        visit(ctx.stmt());
        return null;
    }

    @Override
    public Ident visitReturn(CompilerParser.ReturnContext ctx) {
        if(ctx.exp()==null)
            return null;
        Ident ident=visit(ctx.exp());
        if(ident.isUseBang())
            throw new IllegalArgumentException("!单目运算符只支持在条件表达式中使用");
        if(ident.isFinal()){
            FunctionTb func=symbolTable.getFunction(funcName);
            if(funcName!=null&&!func.isHasIf()&&func.isCanCalculate()){
                if(ident.isArray()){
                    int index=Tool.realParamsSize(ident.getDimensionList(),ident.getRealParams());
                    List<String> values=ident.getValues();
                    if(index<values.size()&&index>=0){
                        symbolTable.getFunction(funcName).getReturnVar().setValue(values.get(index));
                    }
                }
                else
                    symbolTable.getFunction(funcName).getReturnVar().setValue(ident.getValue());
            }
        }
        return ident;
    }

    @Override
    public Ident visitStmtBlock(CompilerParser.StmtBlockContext ctx) {
        Scope parent=symbolTable.getScope();
        addScope(parent);
        visit(ctx.block());
        removeScope();
        return null;
    }

    @Override
    public Ident visitStmtExp(CompilerParser.StmtExpContext ctx) {
        Ident ident=null;
        if(ctx.exp()!=null){
            ident=visit( ctx.exp() );
            if(ident.isUseBang())
                throw new IllegalArgumentException("!单目运算符只支持在条件表达式中使用");
        }
        return ident;
    }
                //访问primaryExp的Num分支（number），获取数值的具体类型
    @Override
    public Ident visitNum(CompilerParser.NumContext ctx) {
        return visit(ctx.number());
    }

    //访问number的FloatConst分支（FLOAT_CONST），返回数字类型”float“
    @Override
    public Ident visitFloatConst(CompilerParser.FloatConstContext ctx) {
        Ident ident=new Ident("float",ctx.getText());
        ident.setFinal(true);
        return ident;
    }

    //访问number的IntConst分支（INT_CONST），返回数字类型”int“
    @Override
    public Ident visitIntConst(CompilerParser.IntConstContext ctx) {
        Ident ident=new Ident("int",ctx.getText());
        ident.setFinal(true);
        return ident;
    }


}

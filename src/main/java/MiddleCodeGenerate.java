
import generate.CompilerBaseVisitor;
import generate.CompilerParser;
import ir.IRBuilder;
import ir.Module;
import ir.LLVMContext;
import ir.SmallVector;
import ir.identity.Linkage;
import ir.identity.Opcode;
import ir.identity.ValueType;
import ir.type.ArrayType;
import ir.type.FunctionType;
import ir.type.LLVMType;
import ir.type.PointerType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.*;
import ir.value.function.Function;
import ir.value.instruction.GetElementPtrInst;
import ir.value.instruction.Instruction;
import ir.value.instruction.PHINode;
import ir.value.instruction.store.AllocaInst;
import ir.value.instruction.terminator.BranchInst;
import org.antlr.v4.runtime.tree.ParseTree;
import table.*;
import tool.MyFunctionInterface;
import tool.Tool;

import java.util.*;

//此类用于中间代码生成
public class  MiddleCodeGenerate extends CompilerBaseVisitor<Value> {
    Module module;
    LLVMContext llvmContext;
    IRBuilder irBuilder;
    SymbolTable symbolTable;
    public final HashMap<String, FunctionTb> functionTbs;
    //当前所处作用域
    Scope scope;
    //当前所属函数
    Function function;
    //函数返回值类型，用于给return的访问方法提供类型，懒加载形式
    LLVMType returnType=null;
    //当前作用域要进入的子作用域的索引
    int index=0;
    //浮点常量0
    final Constant fZero;
    //整数常量0
    final Constant iZero;
    //决定局部数组地址存在符号表的ident类中还是basicBlock块的分界大小，大于则存放在ident中
    private final int arrayStoreWayLine;
    //当前函数的结束块
    BasicBlock funcEndBlock=null;
    //if..else..语句的出口块
    BasicBlock ifEndBlock=null;
    //while语句的出口块
    BasicBlock whileEndBlock=null;
    //while的判断语句块
    BasicBlock whileJudgeBlock=null;
    //一个存放beforeStmtBlock的结构,维护beforeStmtBlock的顺序，以便正确完成变量遮罩的分析
    ArrayDeque<BasicBlock> beforeStmtBlockStack=new ArrayDeque<>();
    //每个stmtBlock和它的原始前驱的map
    Map<BasicBlock,BasicBlock> stmtBlockPredecessor=null;
    //while结构中判断的来自非while结构中的基本块前驱，只有一个，即原始前驱，因为break会直接跳到循环出口，加入当前被if..else包围，是不会经过If..else...出口的
    BasicBlock beforeWhileJudeBlock=null;
    //存放的时每个块对应的最新的没被变量遮蔽的标识符的对应的ssa值，即每个块的beforeCover
    ArrayDeque<Map<String,Value>> beforeCoverMap=new ArrayDeque<>();
    //当前基本块对应的最新的没被变量遮蔽的标识符的对应的ssa值
    //需要注意的是，一个函数块的出口ssa映射其实就是它出块的时候最新的ssa映射表，是BasicBlock的成员变量，和beforeCover不是同一个东西
    Map<String,Value> beforeCover=null;
    //记录添加此组数据之前数组已经赋值过的元素数量
    int beforeAddSize=0;

    public MiddleCodeGenerate(Module module, LLVMContext llvmContext, IRBuilder irBuilder, SymbolTable symbolTable,int arrayStoreWayLine) {
        this.module=module;
        this.llvmContext=llvmContext;
        this.irBuilder=irBuilder;
        this.symbolTable=symbolTable;
        functionTbs=symbolTable.getFunction();
        //生成全局标识符，并加入到模块中
        //全局常量
        init(symbolTable.getGlobalFinalVar(),true);
        //全局变量
        init(symbolTable.getGlobalVars(),false);
        fZero=llvmContext.getConstFloat(32,0.0f);
        iZero=llvmContext.getConstInt(32,0);
        this.arrayStoreWayLine=arrayStoreWayLine;
    }

    //更新后继块的信息，比如if...else...的合并块和block嵌套的stmtBlcok的后继块
    //其中lastBlock刚处理完的块，nextBlock是我需要给他提供ssa入口映射的后继块
    public void updateNextBlockSSA(BasicBlock nextBlock,BasicBlock lastBlock){
        if(nextBlock.getCurrentBlock().isEmpty()){
            /*对于下一个块的初始ssa映射（String->Value的关系，即BasicBlock的currentBlock成员）,会依赖前驱块的出口块ssa映射和前驱块的前驱块的出口块ssa映射
                访问完内嵌作用域的时候，需要根据新的block的出口ssa映射中的ssa的键对应的标识符是否是新的block的新定义的同名变量和新定义的变量，对进行不同的操作，以确保下一个块能获取正确的初始ssa映射
                对于新的block的出口ssa映射生成步骤：
                    遍历StmBlock的前驱块的出口映射表，对于这些映射：
                        1）如果当前新的Block的变量遮蔽前最新ssa值表beforeCover含有此标识符，则说明当前块重新定义了此标识符，此时beforeCover中此表示负对应的值时需要的ssa值
                        2）如果beforeCover没有当前标识符，则说明当前块中出口映射currentBlock中此键对应的值就是所需要的ssa值
            */
            nextBlock.setCurrentBlock(initSSAMapping(beforeStmtBlockStack.peekLast(),lastBlock.getCurrentBlock(),beforeCover));
        }
        else{
            //当nextBlock的ssa映射不为空，说明它是有多个前驱，已经有前去块为他初始化过一次或者多次，因此我们需要根据当前提供的ssa映射结合目前nextBlock的ssa映射，生成phiNode指令或者修改旧的phiNode指令的操作数
            nextBlock.initSSAMapping(irBuilder,function,lastBlock,initSSAMapping(beforeStmtBlockStack.peekLast(),lastBlock.getCurrentBlock(),beforeCover));
        }
    }

    //如果函数名代表库函数，初始化对应库函数
    Function initLibFunction(String functionName){
        Function func;
        FunctionType funcTy;
        SmallVector<LLVMType> vector=new SmallVector<>();
        switch (functionName){
            case "getint":
            case "getch":
                funcTy=llvmContext.getFunctionType(llvmContext.getInt32(),vector,0);
                break;
            case "getfloat":
                funcTy=llvmContext.getFunctionType(llvmContext.getFloat32(),vector,0);
                break;
            case "getarray":
                vector.add(llvmContext.getPointerType(llvmContext.getInt32()));
                funcTy=llvmContext.getFunctionType(llvmContext.getInt32(),vector,0);
                break;
            case "getfarray":
                vector.add(llvmContext.getPointerType(llvmContext.getFloat32()));
                funcTy=llvmContext.getFunctionType(llvmContext.getInt32(),vector,0);
                break;
            case "putint":
            case "putch":
                vector.add(llvmContext.getInt32());
                funcTy=llvmContext.getFunctionType(llvmContext.getVoidType(),vector,0);
                break;
            case "putfloat":
                vector.add(llvmContext.getFloat32());
                funcTy=llvmContext.getFunctionType(llvmContext.getVoidType(),vector,0);
                break;
            case "putarray":
                vector.add(llvmContext.getInt32());
                vector.add(llvmContext.getPointerType(llvmContext.getInt32()));
                funcTy=llvmContext.getFunctionType(llvmContext.getVoidType(),vector,0);
                break;
            case "putfarray":
                vector.add(llvmContext.getInt32());
                vector.add(llvmContext.getPointerType(llvmContext.getFloat32()));
                funcTy=llvmContext.getFunctionType(llvmContext.getVoidType(),vector,0);
                break;
            case "putf":
                vector.add(llvmContext.getPointerType(llvmContext.getInt32()));
                vector.add(llvmContext.getInt32());
                funcTy=llvmContext.getFunctionType(llvmContext.getVoidType(),vector,1);
                break;
            case "starttime":
            case "stoptime":
                funcTy=llvmContext.getFunctionType(llvmContext.getVoidType(),vector,0);
                break;
            default:
                throw new IllegalArgumentException("未定义函数");
        }
        func=new Function(funcTy,module,Linkage.ExternalLinkage,functionName,true,false,false);
        return func;
    }


    //初始化所有全局标识符
    void init(LinkedHashMap<String,Ident> map,boolean isConstant){
        for(Ident ident : map.values()){
            LLVMType type=getType(ident);
            String name=ident.getName();
            Constant constant;
            if(ident.isArray()){
                int size=Tool.getGroupSize(ident.getDimensionList(),-1);
                if(size>100&&ident.isAllZero()){
                    GlobalVariable globalVariable=new GlobalVariable(module,type,ident.isFinal(),null,name);
                    ident.setAddress(globalVariable);
                    globalVariable.elementCount=size;
                    continue;
                }
                constant=getConstArray((ArrayType) type,ident.getValues(),ident.getDimensionList());
            }
            else{
                constant=getInitialVal(type,ident.getValue());
                if(isConstant){
                    //全局常量直接存储数值而不是创建GlobalVariable
                    module.addGlobalVariable(name,constant);
                    continue;
                }
            }
            //构造方法自动加入到当前模块的全局变/常量队列队尾，由于全局标识符初始化都是用常量，因此可以一次性生成
            //注意构造函数已经自动把全局标识符加入到module维护的全局标识符hashmap中
            ident.setAddress(new GlobalVariable(module,type,ident.isFinal(),constant,name));
            ident.setIrTy(type);
        }
    }

    //创造一个初始索引列表，即创造一个长度为数组维度+1的SmallVector，并存放号第一个元素0，此0对应对数组基指针的偏移
    public SmallVector<Value> getArrayInitialIndices(List<Integer> dimensions){
        SmallVector<Value> indices=new SmallVector<>(dimensions.size()+1);
        indices.add(iZero);
        return indices;
    }

    //初始化当前条件判断块的后续块
    public void initCondSSA(BasicBlock nextJudge,BasicBlock ifTrue,BasicBlock ifFalse){
        if(ifTrue!=null){
            irBuilder.setBlock(ifTrue);
            ifTrue.initSSAMapping(irBuilder,function,nextJudge,nextJudge.getCurrentBlock());
        }
        if(ifFalse!=null){
            irBuilder.setBlock(ifFalse);
            ifFalse.initSSAMapping(irBuilder,function,nextJudge,nextJudge.getCurrentBlock());
        }
        irBuilder.setBlock(nextJudge);
    }

    //如果当前判断条件是一个数字，根据结果进行跳转
    public void createCondBr(Value value,BasicBlock ifTrue,BasicBlock ifFalse){
        boolean condRes;
        BasicBlock block=irBuilder.getBlock();
        if(value instanceof ConstantInt constantInt){
            int res=constantInt.getValue();
            condRes= res != 0;
        }
        else{
            ConstantFloat constantFloat=(ConstantFloat)value;
            float res=constantFloat.getValue();
            condRes = res != 0.0f;
        }
        if(condRes){
            block.setTerminator(irBuilder.createBr(ifTrue));
            initCondSSA(block,ifTrue,null);
        }
        else{
            block.setTerminator(irBuilder.createBr(ifFalse));
            initCondSSA(block,null,ifFalse);
        }
    }

    //填充二元数组
    public void fillTwoDimensionsArray(CompilerParser.InitValContext ctx,Ident ident){
        List<Integer> dimensions=ident.getDimensionList();
        fillTwoDimensionsArray(ctx,getArrayInitialIndices(dimensions),dimensions,ident.getIrTy(),ident.isBigArray()?ident.getAddress():irBuilder.getBlock().getSSA(ident.getName()),ident.getName(),0,0);
    }

    public void fillTwoDimensionsArray(CompilerParser.InitValContext ctx, SmallVector<Value> indices, List<Integer> dimensions, LLVMType type, Value address, String name, int initialIndex, int dimension){
        List<CompilerParser.InitValContext> list=ctx.initVal();
        int size=dimensions.get(dimension);
        int oneDimension=dimensions.get(1);
        int giveSize=0;
        for(CompilerParser.InitValContext initValCtx:list){
            if(initValCtx.exp()!=null){
                Value value=dereferenceGep(visitExp(initValCtx.exp(),null,false),String.valueOf(function.getTempCounter()));
                getIndex(indices,initialIndex,dimensions);
                Instruction gep=irBuilder.createGep(type,address,indices,String.valueOf(function.getTempCounter()),false,false);
                ifNeedSetFunNAloca(gep);
                irBuilder.createStore(value,gep);
                initialIndex++;
                if(dimension==1)
                    giveSize++;
                else if(initialIndex%oneDimension==0){
                    giveSize++;
                }
            }
            else{
                if(initialIndex%oneDimension!=0){
                    while(initialIndex%oneDimension!=0){
                        getIndex(indices,initialIndex,dimensions);
                        Instruction gep=irBuilder.createGep(type,address,indices,String.valueOf(function.getTempCounter()),false,false);
                        ifNeedSetFunNAloca(gep);
                        irBuilder.createStore(((ArrayType)type).getElementType().isInteger()?iZero:fZero,gep);
                        initialIndex++;
                    }
                    giveSize++;
                }
                fillTwoDimensionsArray(initValCtx,indices,dimensions,type,address,name,initialIndex,dimension+1);
                initialIndex+=oneDimension;
                giveSize++;
            }
        }
        while(giveSize<size){
            if(dimension==0){
                for(int i=0;i<oneDimension;i++,initialIndex++){
                    getIndex(indices,initialIndex,dimensions);
                    Instruction gep=irBuilder.createGep(type,address,indices,String.valueOf(function.getTempCounter()),false,false);
                    ifNeedSetFunNAloca(gep);
                    irBuilder.createStore(((ArrayType)type).getElementType().isInteger()?iZero:fZero,gep);
                }
            }
            else{
                getIndex(indices,initialIndex,dimensions);
                Instruction gep=irBuilder.createGep(type,address,indices,String.valueOf(function.getTempCounter()),false,false);
                ifNeedSetFunNAloca(gep);
                irBuilder.createStore(((ArrayType)type).getElementType().isInteger()?iZero:fZero,gep);
                initialIndex++;
            }
            giveSize++;
        }
    }

    //检查是否需要设置指令value为函数入口块的第一条非alloca类型指令
    public void ifNeedSetFunNAloca(Instruction instruction){
        if(instruction==null)
            return;
        if(function.notAlloca==null&&irBuilder.isFunctionEntry(function)){
            function.notAlloca=instruction;
        }
    }

    //填充超过两个维度的数组
    public void fillMoreDimensionsArray(CompilerParser.InitValContext context, Ident ident){
        List<Integer> dimensions=ident.getDimensionList();
        List<CompilerParser.InitValContext> list=context.initVal();
        //数组是指针PointerType类型，刚开始需要存储偏移量，因此加1
        SmallVector<Value> indices=getArrayInitialIndices(dimensions);
        //扁平赋值
        if(list.size()==Tool.getGroupSize(dimensions,-1)){
            Value address=ident.isBigArray()?ident.getAddress():irBuilder.getBlock().getSSA(ident.getName());
            LLVMType type=ident.getIrTy();
            for(int i=0,len=list.size();i<len;i++){
                CompilerParser.InitValContext ctx=list.get(i);
                Value value=visitExp(ctx.exp(),null,false);
                getIndex(indices,i,dimensions);
                Instruction gep=irBuilder.createGep(type,address,indices,String.valueOf(function.getTempCounter()),false,false);
                ifNeedSetFunNAloca(gep);
                irBuilder.createStore(value,gep);
            }
        }
        //嵌套赋值
        else{
            nestedAssign(list,indices,ident,0,0,false);
        }
    }

    //单值常量二元运算计算，如果操作数都是常量的情况可以直接计算而无需生成指令，后续应该优化成还能处理常量数组?
    public Value ifCanConstCalculateBinary(Value left,Value right,String op){
        switch(op){
            case "+":
            case "-":
            case "*":
            case "/":
            case "%":
            case "<":
            case "==":
            case "!=":
            case "<=":
            case ">=":
            case ">":
            case "&&":
            case "||":
                break;
            default:
                return null;
        }
        if(left instanceof ConstantInt leftV){
            if(right instanceof ConstantInt rightV){
                return constICalculate(leftV,rightV,op);
            }
            else if(right instanceof ConstantFloat rightV){
                return constFCalculate(leftV.getValue(),rightV.getValue(),op);
            }
            else
                return null;
        }
        else if(left instanceof ConstantFloat leftV){
            if(right instanceof ConstantFloat rightV){
                return constFCalculate(leftV.getValue(),rightV.getValue(),op);
            }
            else if(right instanceof ConstantInt rightV){
                return constFCalculate(leftV.getValue(),rightV.getValue(),op);
            }
            else
                return null;
        }
        else
            return null;
    }

    public Value constICalculate(ConstantInt left,ConstantInt right,String op){
        return switch (op){
            case "+"->llvmContext.getConstInt(32,left.getValue()+right.getValue());
            case "-"->llvmContext.getConstInt(32,left.getValue()-right.getValue());
            case "*"->llvmContext.getConstInt(32,left.getValue()*right.getValue());
            case "/"->llvmContext.getConstInt(32,left.getValue()/right.getValue());
            case "%"->llvmContext.getConstInt(32,left.getValue()%right.getValue());
            case "!="->llvmContext.getConstInt(32,left.getValue()!=right.getValue()?1:0);
            case "=="->llvmContext.getConstInt(32,left.getValue()==right.getValue()?1:0);
            case ">"->llvmContext.getConstInt(32,left.getValue()>right.getValue()?1:0);
            case ">="->llvmContext.getConstInt(32,left.getValue()>=right.getValue()?1:0);
            case "<"->llvmContext.getConstInt(32,left.getValue()<right.getValue()?1:0);
            case "<="->llvmContext.getConstInt(32,left.getValue()<=right.getValue()?1:0);
            case "||"->llvmContext.getConstInt(32,(left.getValue()==1||right.getValue()==1)?1:0);
            case "&&"->llvmContext.getConstInt(32,(left.getValue()==1&&right.getValue()==1)?1:0);
            default -> throw new RuntimeException("暂时不支持"+op);
        };
    }

    public Value constFCalculate(float left,float right,String op){
        return switch(op){
            case "+"->llvmContext.getConstFloat(32,left+right);
            case "-"->llvmContext.getConstFloat(32,left-right);
            case "*"->llvmContext.getConstFloat(32,left*right);
            case "/"->llvmContext.getConstFloat(32,left/right);
            case "!="->llvmContext.getConstFloat(32,left!=right?1:0);
            case"=="->llvmContext.getConstFloat(32,left==right?1:0);
            case ">"->llvmContext.getConstFloat(32,left>right?1:0);
            case ">="->llvmContext.getConstFloat(32,left>=right?1:0);
            case "<"->llvmContext.getConstFloat(32,left<right?1:0);
            case "<="->llvmContext.getConstFloat(32,left<=right?1:0);
            default -> throw new RuntimeException("暂时不支持"+op);
        };
    }

    //二元指令
    Value getBinaryOperatorRes(Value left,Value right,String op,String name){
        Value res=ifCanConstCalculateBinary(left,right,op);
        if(res!=null){
            return res;
        }
        left=dereferenceGep(left,String.valueOf(function.getTempCounter()));
        right=dereferenceGep(right,String.valueOf(function.getTempCounter()));
        Instruction instruction;
        if(judgeTypeIsFloat(left)&&judgeTypeIsFloat(right)){
            instruction= getFBinaryOperatorRes(left,right,op,name==null?String.valueOf(function.getTempCounter()):name);
        }
        //只有一个是浮点数需要隐式类型转换
        else if(judgeTypeIsFloat(left)){
            Instruction v=irBuilder.createIToFP(llvmContext.getFloat32(),right,String.valueOf(function.getTempCounter()));
            ifNeedSetFunNAloca(v);
            return getFBinaryOperatorRes(left,v,op,name==null?String.valueOf(function.getTempCounter()):name);
        }
        else if(judgeTypeIsFloat(right)){
            Instruction v=irBuilder.createIToFP(llvmContext.getFloat32(),left,String.valueOf(function.getTempCounter()));
            ifNeedSetFunNAloca(v);
            return getFBinaryOperatorRes(v,right,op,name==null?String.valueOf(function.getTempCounter()):name);
        }
        else{
            instruction= getIBinaryOperatorRes(left,right,op,name==null?String.valueOf(function.getTempCounter()):name);
        }
        ifNeedSetFunNAloca(instruction);
        return instruction;
    }

    //计算的时候，所用的value要么是一个数字常量，要么是一条指令的计算结果
    public boolean judgeTypeIsFloat(Value value){
        return value.getSubClassId()== ValueType.ConstantFPVal||value.getType()==llvmContext.getFloat32()||Opcode.isFloat(value.getSubClassId());
    }

    Instruction getIBinaryOperatorRes(Value v1,Value v2,String op,String name){
        Instruction instruction= switch(op){
            case "+"->irBuilder.createAdd(v1,v2,name);
            case "-"->irBuilder.createSub(v1,v2,name);
            case "*"->irBuilder.createMul(v1,v2,name);
            case "/"->irBuilder.createDiv(v1,v2,name);
            case "%"->irBuilder.createMod(v1,v2,name);
            case ">"->irBuilder.createIGt(v1,v2,name);
            case ">="->irBuilder.createIGe(v1,v2,name);
            case "<"->irBuilder.createILt(v1,v2,name);
            case "<="->irBuilder.createILe(v1,v2,name);
            case "=="->irBuilder.createICmpEq(v1,v2,name);
            case "!="->irBuilder.createINEq(v1,v2,name);

            default -> throw new IllegalArgumentException("不支持"+op+"整型运算");
        };
        ifNeedSetFunNAloca(instruction);
        return instruction;
    }

    Instruction getFBinaryOperatorRes(Value v1,Value v2,String op,String name){
        Instruction instruction= switch (op){
            case "+"->irBuilder.createFAdd(v1,v2,name);
            case "-"->irBuilder.createFSub(v1,v2,name);
            case "*"->irBuilder.createFMul(v1,v2,name);
            case "/"->irBuilder.createFDiv(v1,v2,name);
            case ">"->irBuilder.createFGt(v1,v2,name);
            case ">="->irBuilder.createFGe(v1,v2,name);
            case "<"->irBuilder.createFLt(v1,v2,name);
            case "<="->irBuilder.createFLe(v1,v2,name);
            case "=="->irBuilder.createFCmpEq(v1,v2,name);
            case "!="->irBuilder.createFNEq(v1,v2,name);
            default -> throw new IllegalArgumentException("不支持"+op+"浮点运算");
        };
        ifNeedSetFunNAloca(instruction);
        return instruction;
    }

    //单值常量一元运算计算，如果操作数是常量的情况可以直接计算而无需生成指令，后续应该优化成还能处理常量数组?
    public Value ifCanConstCalculateUnary(Value value,String op){
        if(value instanceof ConstantInt constant){
            return constICalculate(constant,op);
        }
        else if(value instanceof ConstantFloat constant){
            return constFCalculate(constant,op);
        }
        else
            return null;
    }

    //隐式类型转换
    public Value implicitTypeChange(LLVMType needTy,Value value){
        if(value.getType()==needTy||(value.getType() instanceof PointerType pointerType&&pointerType.getPointType()==needTy))
            return value;
        else{
            if(needTy.isFloat()){
                return irBuilder.createIToFP(needTy,value,String.valueOf(function.getTempCounter()));
            }
            else{
                return irBuilder.createFPToSI(needTy,value,String.valueOf(function.getTempCounter()));
            }
        }
    }

    public Value constICalculate(ConstantInt value,String op){
        return switch(op){
            case "+"->value;
            case "-"->llvmContext.getConstInt(32,-value.getValue());
            case "!"->llvmContext.getConstInt(32,value.getValue()==0?1:0);
            default -> throw new IllegalArgumentException("暂时不支持这个符号");
        };
    }

    public Value constFCalculate(ConstantFloat value,String op){
        return switch (op){
            case "+"->value;
            case "-"->llvmContext.getConstFloat(32,-value.getValue());
            case "!"->llvmContext.getConstFloat(32,value.getValue()==0?1.0f:0.0f);
            default -> throw new IllegalArgumentException("暂时不支持这个符号");
        };
    }

    //一元运算
    Value getUnaryOperatorRes(Value value,String op,String name){
        Value res=ifCanConstCalculateUnary(value,op);
        if(res!=null){
            return res;
        }
        value=dereferenceGep(value,String.valueOf(function.getTempCounter()));
        if(op.equals("+"))
            return value;
        Instruction instruction;
        if(judgeTypeIsFloat(value)){
            instruction=getFUnaryOperatorRes(value,op,name==null?String.valueOf(function.getTempCounter()):name);
        }
        else{
            instruction=getIUnaryOperatorRes(value,op,name==null?String.valueOf(function.getTempCounter()):name);
        }
        ifNeedSetFunNAloca(instruction);
        return instruction;
    }

    Instruction getIUnaryOperatorRes(Value value,String op,String name){
        return switch(op){
            case "-" -> irBuilder.createINeg(value,name);
            case "!" -> irBuilder.createNot(value,name);
            default -> throw new IllegalArgumentException("非法");
        };
    }

    Instruction getFUnaryOperatorRes(Value value,String op,String name){
        if(op.equals("-"))
            return irBuilder.createFNeg(value,name);
        throw new IllegalArgumentException("非法单运算符");
    }

    //计算的时候果果value对象实际上是一个指针，需要先取出他的值
    public Value dereferenceGep(Value v,String name){
        if(v instanceof GetElementPtrInst gep){
            v= irBuilder.createLoad(gep.getTargetType(),gep,name);
            ifNeedSetFunNAloca((Instruction) v);
        }
        //全局单值变量，因为全局数组返回的是指向具体元素的gep指令,而全局变量返回的是地址
        else if(v instanceof GlobalVariable globalVariable){
            v=irBuilder.createLoad(globalVariable.getValueType(),globalVariable,name);
        }
        return v;
    }

    //检查nextBlock是否多余，多余则消去，并零令其前驱块改为指向end
    public void deleteRedundantBlock(BasicBlock nextBlock,BasicBlock end){
        //while循环的出口块的前一个块应该指向判断节点.if...else...出口块会在stmtBlock方法处理,函数出口块在函数统一处理
        //当只有一个前驱的时候，需要判断一下里面有没有指令，
        if(nextBlock!=null&&!nextBlock.hasNPredecessorsOrMore(2)){
            //有可能是一个没有指令空快，只是需要吧它消除，并将指向它的块的终结跳转指令消除
            //没有指令说明是个空快且只有一个前驱，那么直接移除，由于赋值的时候如果表达式都是常量会自动计算结果，不会生成指令，因此还要考虑这种情况
            if(nextBlock.head==null&&!nextBlock.hasAssign){
                BasicBlock predecessor=nextBlock.getSinglePredecessor();
                if(predecessor!=null){
                    predecessor.removeInstruction(predecessor.getTerminator());
                    irBuilder.setBlock(predecessor);
                    if(end==whileEndBlock){
                        predecessor.setTerminator(irBuilder.createBr(whileJudgeBlock));
                        nextBlock.removeFromFunc();
                        Map<String,Value> map=initSSAMapping(beforeWhileJudeBlock,predecessor.getCurrentBlock(),beforeCover);
                        whileJudgeBlock.addPhiNodeSource(predecessor,map);
                    }
                    else{
                        predecessor.setTerminator(irBuilder.createBr(end));
                        nextBlock.removeFromFunc();
                        irBuilder.setBlock(end);
                        updateNextBlockSSA(end,predecessor);
                    }
                }
                else{
                    nextBlock.removeFromFunc();
                }
            }
        }
        else if(end==funcEndBlock){
            //跳转到函数结尾
            irBuilder.getBlock().setTerminator(irBuilder.createBr(funcEndBlock));
            end.initSSAMapping(irBuilder.getBlock().getCurrentBlock());
        }
    }

    //获取一个数组的具体索引，其中dereference代表对基指针的偏移数，例如，为0是当前数组，为1是紧挨着当前数组的下一个相同数组类型和规模的数组
    public SmallVector<Value> getVisitArrayIndices(List<CompilerParser.ExpContext> list,int dereference){
        SmallVector<Value> indices=new SmallVector<>(list.size()+1);
        indices.add(llvmContext.getConstInt(32,dereference));
        for (CompilerParser.ExpContext ctx : list) {
            Value value = dereferenceGep(visitExp(ctx,null,false),String.valueOf(function.getTempCounter()));
            indices.add(value);
        }
        return indices;
    }

    //扁平初始话，获取指定位置的索引
    public void getIndex(SmallVector<Value> indices,int index,List<Integer> dimensions){
        //将索引长度恢复为1
        indices.setSize(1);
        int dimension=dimensions.size();
        Value[] indexes=new Value[dimension];
        for(int i=dimension-1;i>=0;i--){
            int groupSize=dimensions.get(i);
            indexes[i]=llvmContext.getConstInt(32,index%groupSize);
            index/=groupSize;
            if(index==0){
                while (--i>=0) {
                    indexes[i]=iZero;
                }
                break;
            }
        }
        indices.addAll(indexes);
    }

    //获取初始化表达式的索引
    public SmallVector<Value> getExpOfArrayIndex(SmallVector<Value> indices,List<Integer> dimension,int size){
        ArrayDeque<Integer> stack=new ArrayDeque<>();
        for(int i=dimension.size()-1;i>=0;i--){
            int dimensionSize=dimension.get(i);
            stack.offer(size%dimensionSize);
            size/=dimensionSize;
            if(size==0){
                while(--i>=0){
                    stack.offer(0);
                }
            }
        }
        while(!stack.isEmpty()){
            indices.add(llvmContext.getConstInt(32,stack.pollLast()));
        }
        return indices;
    }

    //将{...}没有提供值的部分初始化为0
    public boolean supplementZero(LLVMType type,Value address,SmallVector<Value> indices,List<Integer> dimension,int initialSize,Constant zero,boolean force){
        boolean haveAdd=false;
        int groupSize=Tool.getGroupSize(dimension,dimension.size()-2);
        if(force){
            for(int i=0;i<groupSize;i++){
                initSpecificPosArrayPart(type,address,zero,indices,dimension,initialSize);
                initialSize++;
                indices.setSize(1);
            }
        }
        else
            while(initialSize%groupSize!=0){
                initSpecificPosArrayPart(type,address,zero,indices,dimension,initialSize);
                initialSize++;
                indices.setSize(1);
                haveAdd=true;
            }
        return haveAdd;
    }

    //根据已经初始化基础元素的个数初始化的指令位置
    public void initSpecificPosArrayPart(LLVMType type,Value address,Value value,SmallVector<Value> indices,List<Integer> dimension,int initialSize){
        indices.setSize(1);
        indices=getExpOfArrayIndex(indices,dimension,initialSize);
        //计算元素地址
        Instruction gep=irBuilder.createGep(type,address,indices,String.valueOf(function.getTempCounter()),false,false);
        ifNeedSetFunNAloca(gep);
        //存值
        irBuilder.createStore(value,gep);
    }

    //仅适用于数组大小超过两维的
    //处理数组嵌套初始化的赋值方式
    //initialSize是已经初始化的元素的个数
    public void nestedAssign(List<CompilerParser.InitValContext> list, SmallVector<Value> indices,Ident ident,int initialSize,int layer,boolean init){
        List<Integer> dimension=ident.getDimensionList();
        Value address=ident.isBigArray()?ident.getAddress():irBuilder.getBlock().getSSA(ident.getName());
        LLVMType type=ident.getIrTy();
        Constant zero=((ArrayType)((PointerType)address.getType()).getPointType()).getElementType().isInteger()?iZero:fZero;
        List<Integer> dimensionList=ident.getDimensionList();
        //直接子元素的分组的数量
        int groupSize=dimensionList.get(layer);
        //最内层数组的大小
        int innerGroupSize=dimensionList.get(dimensionList.size()-1);
        //当前维度元素的最内层数组的个数
        int innerGroupNum=Tool.getInnerGroupNum(dimensionList,layer);
        //已经初始化的最内层数组的个数
        int innerGroup=0;
        //已初始化的直接子元素的个数
        int elementNum=0;
        for(int i=0,len=list.size();i<len;i++){
            CompilerParser.InitValContext ctx=list.get(i);
            if(ctx.exp()==null&&(ctx.initVal()==null||ctx.initVal().isEmpty())){
                if(init){
                    //补齐一行
                    if(supplementZero(type,address,indices,dimension,initialSize,zero,false)){
                        initialSize+=innerGroupSize*(initialSize/innerGroupSize+1);
                        innerGroup++;
                    }
                    supplementZero(type,address,indices,dimension,initialSize,zero,true);
                    initialSize+=innerGroupSize;
                    innerGroup++;
                }
                else{
                    initZeroArrayPart(address,dimension,layer,indices,zero,0);
                    elementNum++;
                    initialSize+=innerGroupSize*innerGroupNum;
                }
            }
            else if(ctx.children.size()>1){
                if(init){
                    if(supplementZero(type,address,indices,dimension,initialSize,zero,false)){
                        initialSize+=innerGroupSize*(initialSize/innerGroupSize+1);
                        innerGroup++;
                    }
                    innerGroup++;
                }
                else
                    elementNum++;
                //访问下一个维度
                nestedAssign(ctx.initVal(),indices,ident,initialSize,layer+1,init);
                if(init)
                    initialSize+=innerGroupSize;
                else
                    initialSize+=innerGroupSize*innerGroupNum;
            }
            else {
                if(!init){
                    innerGroup=elementNum*innerGroupNum;
                    elementNum=0;
                    init=true;
                }
                Value value=dereferenceGep(visitExp(ctx.exp()),String.valueOf(function.getTempCounter()));
                //当进入维度小于实际所处维度的时候，需要处理
                initSpecificPosArrayPart(type,address,value,indices,dimension,initialSize);
                initialSize++;
                if(initialSize%innerGroupSize==0){
                    innerGroup++;
                }
            }
        }
        if(innerGroup!=0||initialSize%innerGroupSize!=0){
            if(supplementZero(type,address,indices,dimension,initialSize,zero,false)){
                initialSize=innerGroupSize*(initialSize/innerGroupSize+1);
                innerGroup++;
            }
            int size;
            if(layer>=dimensionList.size()-2)
                size=1;
            else
                size=groupSize*innerGroupNum;
            while(innerGroup<size){
                for(int i=0;i<innerGroupSize;i++){
                    initSpecificPosArrayPart(type,address,zero,indices,dimension,initialSize);
                    initialSize++;
                }
                innerGroup++;
            }
        }
        else{
            while(elementNum<groupSize){
                indices.setSize(layer+1);
                indices.add(llvmContext.getConstInt(32,elementNum));
                initZeroArrayPart(address,dimension,layer,indices,zero,0);
                elementNum++;
            }
        }
    }

    public void initZeroArrayPart(Value address,List<Integer> dimension,int layer,SmallVector<Value> indices,Constant zero,int initialSize){
        int size=Tool.getGroupSize(dimension,layer);
        for(int i=0;i<size;i++){
            indices.setSize(1);
            indices=getExpOfArrayIndex(indices,dimension,initialSize);
            Instruction gep=irBuilder.createGep(((PointerType)address.getType()).getPointType(),address,indices,String.valueOf(function.getTempCounter()),false,false);
            ifNeedSetFunNAloca(gep);
            irBuilder.createStore(zero,gep);
            initialSize++;
        }
    }

    //获得类型
    LLVMType getType(Ident ident){
        String identType=ident.getType();
        //基础类型
        LLVMType baseType = getBaseType(identType);
        if(ident.isArray()){
            List<Integer> dimensionList=ident.getDimensionList();
            int dimensionCount=dimensionList.size();
            //从数组最内层开始创造数组类型
            ArrayType arrayType=llvmContext.getArrayType(baseType,dimensionList.get(dimensionCount-1));
            for(int i=dimensionCount-2;i>=0;i--){
                arrayType=llvmContext.getArrayType(arrayType,dimensionList.get(i));
            }
            return arrayType;
        }
        else
            return baseType;
    }

    public LLVMType getBaseType(String type){
        return switch (type) {
            case "int" -> llvmContext.getInt32();
            case "float" -> llvmContext.getFloat32();
            case "boolean" -> llvmContext.getInt1();
            case "void"->llvmContext.getVoidType();
            default -> throw new IllegalArgumentException("检查标识符类型"+type);
        };
    }

    public float getFloatV(String value){
        if(value.contains(".")||value.contains("e")||value.contains("E")){
            Scanner scanner = new Scanner(value).useLocale(Locale.US);
            float res = scanner.nextFloat();
            scanner.close();
            return res;
        }
        else
            return geIntV(value);
    }

    //根据基本类型获取ident存储的string形式的值对应整型常量的方式
    public Constant getInitialVal(LLVMType type,String value){
        if(type.isInteger()){
            return llvmContext.getConstInt(type.getBitNum(),(int)getFloatV(value));
        }
        else if(type.isFloat()){
            return llvmContext.getConstFloat(type.getBitNum(),getFloatV(value));
        }
        else if(type.isDouble()){
            return llvmContext.getConstInt(type.getBitNum(),Integer.parseInt(value));
        }
        else
            throw new IllegalArgumentException("没有这个基础类型");
    }



    //获取常量数组
    public ConstArray getConstArray(ArrayType arrayType,ArrayList<String> list,List<Integer> dimensionList){
        //一维数组
        if(dimensionList.size()==1)
            return getSimpleConstArray(arrayType,list,0);
        //多维数组
        else {
            return getAllSubConstArray(arrayType,list,dimensionList,0,0);
        }
    }

    //检查是否有发生变量遮罩的问题
    public void checkIfCover(BasicBlock block,String name){
        //对于存放在Ident的大数组地址不用管理的原因时不同作用域中的Ident对象时不同的
        //{}内才有beforeCover，全局标识符是不用管理ssa的，因为它从内存存取
        if(beforeCover!=null){
            Map<String,Value> currentSSA=block.getCurrentBlock();
            //如果当前变量在声明前，已经有一个ssa，说明时变量遮蔽，存入当前的存放变量遮蔽前最新值的ssa映射beforeCover中
            if(currentSSA.containsKey(name)){
                beforeCover.put(name,currentSSA.get(name));
            }
        }
    }

    /*
        获取后继块的初始ssa映射
        continue直接跳转到循环的条件块，break直接跳转到循环的结束块以及单次循环体结束会忽略中间的if..else...的控制结构，，return会直接到达函数出口块
        因此方法会从当前最近的stmtBlock的前驱开始，逐层处理变量遮蔽和ssa更新的情况，直到找到目标的前驱firstBeforeStmtBlock
    */
    //firstBeforeStmtBlock是目标控制结构的前驱,block是当前控制块
    public Map<String,Value> initSSAMapping(BasicBlock firstBeforeStmtBlock,BasicBlock block,boolean needSavePop){
        ArrayDeque<BasicBlock> savePredecessor=null;
        ArrayDeque<Map<String,Value>> saveBeforeCovers=null;
        Map<String,Value> currenSSAMap=block.getCurrentBlock();
        //当needSavePop为true的时候，代表当前处于非正常退出情况，也就是continue、if..else...、return，此时我们需要保存存储的嵌套stmtblock原始前驱的顺序和变量遮蔽前最新ssa值表的内容，因为后续退出还要使用
        if(needSavePop){
            savePredecessor=new ArrayDeque<>();
            saveBeforeCovers=new ArrayDeque<>();
            TraverseLayerByLayer(firstBeforeStmtBlock,savePredecessor,saveBeforeCovers,currenSSAMap);
        }
        else
            TraverseLayerByLayer(firstBeforeStmtBlock,currenSSAMap);
        //由于直接的前驱块可能还要用来初始化出口块的信息，
        currenSSAMap=initSSAMapping(beforeStmtBlockStack.peekLast(),currenSSAMap,beforeCoverMap.peekLast());
        if(needSavePop){
            while(!savePredecessor.isEmpty()){
                beforeStmtBlockStack.offer(savePredecessor.pollLast());
                beforeCoverMap.offer(saveBeforeCovers.pollLast());
            }
        }
        return currenSSAMap;
    }

    //不需要存储出栈信息情况下的逐层处理并得出正确的应提供的ssa入口映射
    public void TraverseLayerByLayer(BasicBlock firstBeforeStmtBlock,Map<String,Value> currenSSAMap){
        while(beforeStmtBlockStack.peekLast()!=firstBeforeStmtBlock){
            BasicBlock predecessor=beforeStmtBlockStack.pollLast();
            Map<String,Value> preBeforeCover=beforeCoverMap.pollLast();
            currenSSAMap=initSSAMapping(predecessor,currenSSAMap,preBeforeCover);
        }
    }

    //需要存储出栈信息情况下的逐层处理并得出正确的应提供的ssa入口映射
    public void TraverseLayerByLayer(BasicBlock firstBeforeStmtBlock,ArrayDeque<BasicBlock> savePredecessor, ArrayDeque<Map<String,Value>> saveBeforeCovers,Map<String,Value> currenSSAMap){
        while(beforeStmtBlockStack.peekLast()!=firstBeforeStmtBlock){
            BasicBlock predecessor=beforeStmtBlockStack.pollLast();
            Map<String,Value> preBeforeCover=beforeCoverMap.pollLast();
            savePredecessor.offer(predecessor);
            saveBeforeCovers.offer(preBeforeCover);
            currenSSAMap=initSSAMapping(predecessor,currenSSAMap,preBeforeCover);
        }
    }

    /*
        例子:{
                ....(1)
                {
                    ....(2)
                }
                ....(3)
             }
             上面的例子中(2)有自己的变量遮罩前最新ssa值的ssa映射beforeCover（MiddleCodeGenerate成员变量）和自己的出口块映射currentBlock
             此时（3）需要根据（2）的beforeCover、currentBlock以及（1）的currentBlock来生成入口块作用域
             由于（1）和（3）实际上处于同一个作用域，不会定义当前作用域中定义语句定义过的标识符，因此（3）的beforeCover实际上是（1）的beforeCover的发展,
             但由于每个基本快的beforeCover在基本块遍历结束的时候不应该被别的基本块影响，因此（3）的入口块会浅拷贝（1）的beforeCover
        上面的例子是block里面嵌套一个stmtBlock的简单情况，
     */
    //当要计算一个stmtBlock的后继块（上面的（3））的其中一个来源给自己的入口ssa映射表的时候，
    //需要此stmtBlock的直接原始前驱preStmtBlock(上面的（1）)的出口ssa映射表，
    //需要stmtBlock的出口映射表currentBlockSSAMap还有变量遮蔽前最新ssa值表nowBlockBeforeCover
    public Map<String,Value> initSSAMapping(BasicBlock preStmtBlock,Map<String,Value> currentBlockSSAMap,Map<String,Value> nowBlockBeforeCover){
        Map<String,Value> res=new HashMap<>();
        //遍历原始前驱的ssa映射，以便忽略新定义的非变量遮蔽的标识符也加入当前生成的ssa入口映射中
        if(preStmtBlock==null)
            return currentBlockSSAMap;
        Map<String,Value> preSSAMap=preStmtBlock.getCurrentBlock();
        for(Map.Entry<String,Value> entry:preSSAMap.entrySet()){
            String key=entry.getKey();
            //小的局部数组放在ssa里面，不用变，因为ssa映射里面存的只是它的地址
            Value value=entry.getValue();
            if(Tool.judgeIsArray(value)){
                res.put(key,value);
                continue;
            }
            if(nowBlockBeforeCover.containsKey(key)){
                //当变量被遮蔽，取被遮蔽前的最新值
                res.put(key,nowBlockBeforeCover.get(key));
            }
            else {
                //否则直接取最新的ssa版本值
                res.put(key,currentBlockSSAMap.get(key));
            }
        }
        return res;
    }

    //给循环判断块的phiNode节点增加来源，因为创建的时候已经是PhiNode的形式，因此可直接添加操作数
    public void changWhileJudgePhiNode(boolean needSavePop){
        BasicBlock block=irBuilder.getBlock();
        Map<String,Value> SSAMap=initSSAMapping(beforeWhileJudeBlock,block,needSavePop);
        whileJudgeBlock.addPhiNodeSource(block,SSAMap);
    }

    //根据函数结束块的前驱来生成返回值的PhiNode指令，然后返回
    public void initFunctionEndBlock(){
        LLVMType returnTy=((FunctionType)function.getValueType()).getReturnType();
        if(returnTy==llvmContext.getVoidType()){
            funcEndBlock.setTerminator(irBuilder.createReturn());
            return;
        }
        SmallVector<BasicBlock> predecessors=funcEndBlock.getAllPredecessors();
        if(predecessors.getSize()==1){
            BranchInst branchInst=(BranchInst)predecessors.getElement(0).getTerminator();
            Value value=branchInst.getValue();
            if(value==null){
                throw new IllegalArgumentException("有路径没有返回值");
            }
            funcEndBlock.setTerminator(irBuilder.createReturn(value));
            return;
        }
        irBuilder.setBlock(funcEndBlock);
        PHINode phiNode=(PHINode) irBuilder.createPhiNode(returnTy,"result");
        predecessors.createPhiNode(MyFunctionInterface.createProcessor(block->{
            BranchInst terminator=(BranchInst) block.getTerminator();
            Value value=terminator.getValue();
            if(value==null){
                throw new IllegalArgumentException("有路径没有返回值");
            }
            phiNode.addIncoming(value,block);
            return false;
        }));
        funcEndBlock.setTerminator(irBuilder.createReturn(phiNode));
    }

    //根据当前while的第一个前驱块，也就是非当前while的控制流接口的基本块的出口ssa映射来生成循环判断入口块的ssa映射表
    public void initWhileJudge(BasicBlock whileJudge,BasicBlock predecessor){
        Map<String,Value> ssaVersion=predecessor.getCurrentBlock();
        Map<String,Value> initialSSAVersion=new HashMap<>();
        irBuilder.setBlock(whileJudge);
        for(String key:ssaVersion.keySet()){
            Value value=ssaVersion.get(key);
            //小的局部数组放在ssa里面，不用变
            if(Tool.judgeIsArray(value)){
                initialSSAVersion.put(key,value);
                continue;
            }
            PHINode phiNode=(PHINode) irBuilder.createPhiNode(value.getType(),function.getName(key));
            phiNode.addIncoming(value,predecessor);
            initialSSAVersion.put(key,phiNode);
        }
        whileJudge.setCurrentBlock(initialSSAVersion);
    }

    //获取多维数组数组直接的元素。多维数组的子元素的对应类型是ArrayType类型
    public ConstArray getAllSubConstArray(ArrayType arrayType,ArrayList<String> list,List<Integer> dimensionList,int layer,int index){
        int elementLength=arrayType.getElementNums();
        ConstArray[] array=new ConstArray[elementLength];
        int groupSize=Tool.getGroupSize(dimensionList,layer);
        int num=0;
        //第二维,dimensionList的长度是维数
        if(layer==dimensionList.size()-2){
            ArrayType elementType=(ArrayType)arrayType.getContainedType();
            for(int i=index;num<elementLength;i+=groupSize){
                array[num++]=getSimpleConstArray(elementType,list,i);
            }
        }
        else{
            for(int i=0;num<elementLength;i++){
                array[num++]=getAllSubConstArray((ArrayType) arrayType.getContainedType(),list,dimensionList,layer+1,index+i*groupSize);
            }
        }
        return arrayType.getLlvmContext().getConstArray(arrayType,array);
    }

    //获取一维数组
    public ConstArray getSimpleConstArray(ArrayType type,ArrayList<String> list,int index){
        //当前维度元素数量
        int size=type.getElementNums();
        LLVMType elementType=type.getElementType();
        Constant[] constants=new Constant[size];
        for(int i=index;i<index+size;i++){
            constants[i-index]=getInitialVal(elementType,list.get(i));
        }
        return llvmContext.getConstArray(type,constants);
    }

    //初始化函数返回值不可变参数类型
    public SmallVector<LLVMType> initParams(List<Ident> params){
        //无参函数
        if(params==null){
            return new SmallVector<>(0);
        }
        SmallVector<LLVMType> res=new SmallVector<>(params.size());
        LLVMType type;
        for(Ident ident : params){
           if(ident.isArray()){
               //当形参是数组，需要进行降维处理，LVal还可能出现在变量的左值或者右值中，因此在此处接收到的返回值的是统一标识符内容直接地址的形式。需要再进行一次gep操作，后续需要优化
                type=setFArgsType(ident.getDimensionList(),ident);
           }
           else
               type=getBaseType(ident.getType());
           res.add(type);
        }
        return res;
    }

    //当形参是数组的时候，获取形参原本类型降维后的类型
    public LLVMType setFArgsType(List<Integer> dimensions, Ident ident){
        int size=dimensions.size();
        //基础元素类型
        LLVMType baseType=getBaseType(ident.getType());
        if(size==1){
            return llvmContext.getPointerType(baseType);
        }
        else{
            //忽略第一个维度，降维处理，参数在语义分析的时候，没有填写维数的维度补了0
            //从最后一维开始创造数组类型
            ArrayType arrayType=llvmContext.getArrayType(baseType,dimensions.get(size-1));
            for(int i=size-2;i>0;i--){
                arrayType=llvmContext.getArrayType(arrayType,dimensions.get(i));
            }
            return llvmContext.getPointerType(arrayType);
        }
    }

    //当变量是函数形参数组的时候获取索引的方式
    //当非传递实参使用数组的时候，sysy看起来是索引数必须与维数相等？待测试
    public Instruction getArgArrayIndices(List<CompilerParser.ExpContext> list,Value address,String name){
        int len=list.size();
        SmallVector<Value> indices=new SmallVector<>(len);
        if(len==1){
            indices.add(dereferenceGep(visitExp(list.getFirst(),null,false),String.valueOf(function.getTempCounter())));
        }
        else{
            for(int i=0;i<len;i++){
                indices.add(dereferenceGep(visitExp(list.get(i),null,false),String.valueOf(function.getTempCounter())));
            }
        }
        return irBuilder.createGep((((PointerType)address.getType()).getPointType()),address,indices,function.getName(name),true,true);
    }

    //将不同进制的整数数转为十进制整数
    public int geIntV(String v){
        boolean neg=false;
        if(v.startsWith("-")){
            neg=true;
            v=v.substring(1);
        }
        int value;
        if(v.startsWith("0x")||v.startsWith("0X")){
            value= Integer.parseInt(v.substring(2), 16);
        }
        else if(v.startsWith("0")&&v.length()>1){
            value= Integer.parseInt(v.substring(1), 8);
        }
        else
            value= Integer.parseInt(v);
        if(neg)
            value=-value;
        return value;
    }

    public int getScopeIndex(){
        return index;
    }

    public void setScopeIndex(int index){
        this.index=index;
    }

    public BasicBlock getFuncEndBlock() {
        return funcEndBlock;
    }

    public void setFuncEndBlock(BasicBlock funcEndBlock) {
        this.funcEndBlock = funcEndBlock;
    }

    @Override
    public Value visitFuncDef(CompilerParser.FuncDefContext ctx) {
        FunctionTb functionTb=symbolTable.getFunction(ctx.IDENT().getText());
        //将当前作用域调整位函数的作用域,重置作用域指针
        scope=functionTb.getScope();
        setScopeIndex(0);
        //初始化参数类型
        SmallVector<LLVMType> params=initParams(functionTb.getParams());
        //创造函数信息类
        FunctionType functionType=llvmContext.getFunctionType(getType(functionTb.getReturnVar()),params,0);
        String funcName=functionTb.getName();
        //创造函数
        this.function=new Function(functionType,module, Linkage.ExternalLinkage,funcName,false,!functionTb.isCanCalculate(),functionTb.isLeaf());
        if(funcName.equals("main")){
            module.setMainFunction(function);
        }
        //创造和设置函数的出口块和入口块
        BasicBlock entry=irBuilder.createBasicBlock("entry",function,null);
        BasicBlock funcEndBlock=irBuilder.createBasicBlock("endBlock",function,null);
        setFuncEndBlock(funcEndBlock);
        function.endBlock=funcEndBlock;
        function.setEntry(entry);
        irBuilder.setBlock(entry);
        //初始化参数
        function.initialArgument(entry);
        //创建属于新函数的存放stmtBlock的原始前驱的map
        stmtBlockPredecessor=new HashMap<>();
        beforeCover=new HashMap<>();
        //访问函数
        visitBlock(ctx.block(),funcEndBlock);
        irBuilder.setBlock(funcEndBlock);
        //在函数的出口块根据需要生成phiNode，并return
        initFunctionEndBlock();
        this.function=null;
        this.funcEndBlock=null;
        this.returnType=null;
        return null;
    }

    @Override
    public Value visitVarDecl(CompilerParser.VarDeclContext ctx) {
        //全局标识符不再访问，已经初始化完了
        if(function==null)
            return null;
        LLVMType baseType=getBaseType(ctx.bType().getText());
        List<CompilerParser.VarDefContext> list=ctx.varDef();
        for(CompilerParser.VarDefContext p:list){
            visitVarDef(p,baseType);
        }
        return null;
    }

    @Override
    public Value visitConstDecl(CompilerParser.ConstDeclContext ctx) {
        //全局标识符不再访问，已经初始化完了
        if(function==null)
            return null;
        List<CompilerParser.ConstDefContext> list=ctx.constDef();
        for(CompilerParser.ConstDefContext p:list){
            visitConstDef(p);
        }
        return null;
    }

    public void visitVarDef(CompilerParser.VarDefContext ctx, LLVMType baseType) {
        BasicBlock block=irBuilder.getBlock();
        String name=ctx.IDENT().getText();
        //检查变量遮蔽
        checkIfCover(block,name);
        Ident ident=scope.getIdent(name);
        LLVMType type=getType(ident);
        ident.setIrTy(type);
        if(type instanceof ArrayType arrayType){
            //创建alloca指令的时候，它的type会被包装成一个PointerType指针类
            AllocaInst allocaInst=irBuilder.createAlloca(function,type,function.getName(name));
            if(arrayType.getSmallestElementSize()>arrayStoreWayLine){
                ident.setBigArray(true);
                ident.setAddress(allocaInst);
            }
            else{
                //小数组的地址存到当前块维护的ssa映射中，要访问直接从次数获取基地址，再用gep指令生成具体地址
                 block.addSSA(name,allocaInst);
            }
            if(ctx.initVal()!=null){
                visitInitVal(ctx.initVal(),ident,baseType);
            }
        }
        else{
            //新建ssa值
            if(ctx.initVal()!=null){
                Value value=visit(ctx.initVal());
                if(value instanceof GetElementPtrInst||value instanceof GlobalVariable)
                    value=dereferenceGep(value,function.getName(name));
                block.addSSA(name,value);
            }
            else
                //没有赋值的化先占位，以确保正确处理变量遮蔽的问题
                block.addSSA(name,type.isInteger()?iZero:fZero);
        }
    }

    @Override
    public Value visitInitVal(CompilerParser.InitValContext ctx) {
        if(ctx.exp()!=null){
            return visitExp(ctx.exp(),null,false);
        }
        else{
            throw new IllegalArgumentException("此方法只用于获取单值");
        }
    }

    //此处返回的是if..else..执行完毕后将要跳转到的基本块
    public void visitIfElse(CompilerParser.IfElseContext ctx,BasicBlock end) {
        BasicBlock beforeStmtBlock=irBuilder.getBlock();
        //增加嵌套的前驱块和其对应的嵌套ssa
        beforeStmtBlockStack.offer(beforeStmtBlock);
        beforeCoverMap.offer(beforeCover);
        List<CompilerParser.StmtContext> list=ctx.stmt();
        int size=list.size();
        //存储上一层if..else..的出口块，因为当前if..else..会生成新的出口块，生成完换回来就好
        BasicBlock store=ifEndBlock;
        BasicBlock ifTrue=irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()),function,end);
//        ifTrue.initSSAMapping(beforeStmtBlock.getCurrentBlock());
        BasicBlock ifFalse=null;
        if(size>1){
            ifFalse=irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()),function,end);
        }
        //创建出口块rB
        ifEndBlock=irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()),function,end);
        visitCond(ctx.cond(),ifTrue,ifFalse==null?ifEndBlock:ifFalse);
        for(int i=0;i<size;i++){
            BasicBlock block=i==0?ifTrue:ifFalse;
            irBuilder.setBlock(block);
            if(block.hasNPredecessorsOrMore(1))
                visitStmt(list.get(i),ifEndBlock);
            else
                block.removeFromFunc();
        }
        //如果结束块没有出口，说明都异常退出，删除统一结束块
        if(ifEndBlock.hasNPredecessorsOrMore(1)){
            irBuilder.setBlock(ifEndBlock);
            ifEndBlock.setTerminator(irBuilder.createBr(end));
            irBuilder.setBlock(end);
            end.initSSAMapping(irBuilder,function,ifEndBlock,ifEndBlock.getCurrentBlock());
            irBuilder.setBlock(ifEndBlock);
        }
        else{
            ifEndBlock.removeFromFunc();
        }
        //恢复状态
        ifEndBlock=store;
        beforeStmtBlockStack.pollLast();
        beforeCover=new HashMap<>(beforeCoverMap.pollLast());
    }

    //while条件为假和break都会跳转到新的whileEndBlock块，即while的出口，return语句会直接跳转到函数的出口快，continue会跳转到当前while的whileJudgeBlock，即while条件的判断块
    public void visitWhile(CompilerParser.WhileContext ctx,BasicBlock end) {
        //保存上一个while控制结构的信息，没有的话保存的是null
        BasicBlock preWhileEndBlock=whileEndBlock;
        BasicBlock preWhileJudge=whileJudgeBlock;
        BasicBlock preWhilePredecessor=beforeWhileJudeBlock;
        BasicBlock stmtPredecessor=irBuilder.getBlock();
        beforeCoverMap.offer(beforeCover);
        beforeStmtBlockStack.offer(stmtPredecessor);
        beforeWhileJudeBlock=stmtPredecessor;
        BasicBlock judge=irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()),function,end);
        irBuilder.createBr(judge);
        whileJudgeBlock=judge;
        //while的判断快需要特殊对待，对于前驱块的出口映射需要要全部变成PhiNode指令，以方便后续插入来源块和值，后续也可以尝试只有一个来源的时候优化？
        initWhileJudge(whileJudgeBlock,stmtPredecessor);
        BasicBlock ifTrue=irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()),function,end);
        //创建出口块并初始化它的ssa映射，因为当前判断条件快是一开始就创建phinode节点，因此直接使用即可
        whileEndBlock=irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()),function,end);
        //访问条件判断块
        visitCond(ctx.cond(),ifTrue,whileEndBlock);
        //访问循环体
        irBuilder.setBlock(ifTrue);
        visitStmt(ctx.stmt(),whileEndBlock);
        //访问完循环体之后，跳到循环统一结束块，另其跳转到下一个块，也就是end，并初始化它的ssa映射
        irBuilder.setBlock(whileEndBlock);
        if(whileEndBlock.hasNPredecessorsOrMore(1)){
            irBuilder.getBlock().setTerminator(irBuilder.createBr(end));
            end.initSSAMapping(whileEndBlock.getCurrentBlock());
        }
        else{
            whileEndBlock.removeFromFunc();
        }
        //将irBuilder的定位切换到下一个块
        irBuilder.setBlock(end);
        //恢复信息
        whileJudgeBlock=preWhileJudge;
        whileEndBlock=preWhileEndBlock;
        beforeWhileJudeBlock=preWhilePredecessor;
        beforeStmtBlockStack.pollLast();
        beforeCover=new HashMap<>(beforeCoverMap.pollLast());
    }

    /*
        nextBlock是当前stmtBlock整体控制流的所有正常控制流的终点，当前stmtBlock的正常证明周期在nextBlock块后结束
        非正常情况指的是：
                    （1）return，return不会返回到控制流的统一出口块，而是返回到函数的统一出口块
                    （2）break，break只会返回到循环的统一出口块，对于if...else...的统一出口块是不经过的
                    （3）continue，continue只会回到循环的判断入口块，对于if...else...的统一出口块是不经过的
        特殊情况：while的循环体的最后一个基本块是返回到条件判断块，而不是跳转到正常出口nextBlock
     */
    public boolean visitStmtBlock(CompilerParser.StmtBlockContext ctx,BasicBlock nextBlock) {
        //记录旧信息
        int preSubScope=getScopeIndex();//当前应当访问的子作用域的索引
        Scope preScope=scope;//当前作用域
        beforeCover=new HashMap<>();//StmtBlock入口基本块的beforeCoverMap
        //进入子作用域的符号表
        scope=scope.getScope(preSubScope);
        //访问StmtBlock的内容
        boolean res=visitBlock(ctx.block(),nextBlock);
        //存储当前的StmtBlock最后一个控制流上最后一个基本块，也就是irBuilder当前的基本块(入口块和出口块对应的基本基本块可能是同一个基本块，当前讲的是逻辑上的入口块和出口块)
        BasicBlock lastBlock=irBuilder.getBlock();
        //res代表再一个{}内直接嵌套的一个{}是否有return语句
        if(res){
            //恢复信息
            scope=preScope;
            //更新下一个该访问的自作用域索引
            setScopeIndex(preSubScope+1);
            return true;
        }
        /*
             当前的stmtBlock，它可能是:
                                1)if..else..的其中一个stmtBlock，
                                2)也可能是while的stmtBlock
                                3)也可能是Block的一个内嵌作用域stmtBlock
             当前的nextBlock，它可能是
                                1)if...else...的统一出口块
                                2)while...的统一出口块
                                3)Block中嵌套的stmtBlock的下一个基本块
        */
        //改变下一个作用域的ssa映射
        //由于while的末尾块需要返回到条件判断，已经统一处理过了不用再处理
        //只要出口块不是while结构的出口块，可以直接设置和改变其ssa信息，因为while结构访问完循环体后应该回到条件判断，而函数出口块不会作为stmtBlock的nextBlock
        //此条件下主要使用于if...else..出口块，还有嵌套作用域的出口块
        if(lastBlock.getTerminator()==null&&lastBlock!=nextBlock&&lastBlock!=whileEndBlock&&lastBlock.hasNPredecessorsOrMore(1)){
            if(nextBlock!=whileEndBlock){
                irBuilder.getBlock().setTerminator(irBuilder.createBr(nextBlock));
                irBuilder.setBlock(nextBlock);
                //更新后继块信息
                updateNextBlockSSA(nextBlock,lastBlock);
            }
            else{
                if(lastBlock.hasNPredecessorsOrMore(1)){
                    irBuilder.getBlock().setTerminator(irBuilder.createBr(whileJudgeBlock));
                    //修改循环判断块的PhiNode
                    beforeCoverMap.offer(beforeCover);
                    changWhileJudgePhiNode(false);
                    beforeCoverMap.pollLast();
                    irBuilder.setBlock(whileJudgeBlock);
                }
            }
        }
        //恢复信息
        scope=preScope;
        //更新下一个该访问的自作用域索引
        setScopeIndex(preSubScope+1);
        return false;
    }

    /*
        end是当前stmtBlock整体控制流的所有正常控制流的终点，当前stmtBlock的正常证明周期在nextBlock块后结束
        非正常情况指的是：
                    （1）return，return不会返回到控制流的统一出口块，而是返回到函数的统一出口块
                    （2）break，break只会返回到循环的统一出口块，对于if...else...的统一出口块是不经过的
                    （3）continue，continue只会回到循环的判断入口块，对于if...else...的统一出口块是不经过的
        特殊情况：while的循环体的最后一个基本块是返回到条件判断块，而不是跳转到正常出口end
        因此需要判断end是否和当前所处while的出口块是同一个对象创造跳转指令
     */
    //此end代表当前控制结构的出口块或者所处Block的下一个基础块，比如说if...else...的出口块，while..的出口块，注意出口块只进行phiNode节点的创建，如果是end是函数出口块会由一个返回值指令，但都在if..else..,while..,FuncDef的访问方法中实现对出口快的操作
    public boolean visitBlock(CompilerParser.BlockContext ctx,BasicBlock end) {
        int preScopeIndex=getScopeIndex();
        setScopeIndex(0);
        BasicBlock nextBlock = null;
        //对于内嵌作用域的前驱，用于维护作用中不同块的变量遮蔽前最新SSA，也就是beforeCover
        List<CompilerParser.BlockItemContext> list = ctx.blockItem();
        for (CompilerParser.BlockItemContext item : list) {
            if (item.stmt() != null) {
                CompilerParser.StmtContext stmt = item.stmt();
                //block执行完此stmt会跳转到会跳转到再block的整体控制流中stmt的下一个基本块
                if (stmt instanceof CompilerParser.StmtBlockContext||stmt instanceof CompilerParser.IfElseContext || stmt instanceof CompilerParser.WhileContext) {
                    //进入内嵌块的话会吧当所属块设置为的beforeStmtBlock,并加入beforeStmtBlockStack中,并在访问完之后取出
                    if(stmt instanceof CompilerParser.StmtBlockContext){
                        //要到新块的时候把当前基本块的beforeCover保存，stmtBlock后继续将浅拷贝beforeCover生成新对象然后使用即可
                        beforeCoverMap.offer(beforeCover);
                        //增加嵌套的前驱块
                        BasicBlock block=irBuilder.getBlock();
                        beforeStmtBlockStack.offer(block);
                        BasicBlock next=irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()), function, end);
                        irBuilder.getBlock().setTerminator(irBuilder.createBr(next));
                        irBuilder.setBlock(next);
                        next.initSSAMapping(block.getCurrentBlock());
                    }
                    nextBlock = irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()), function, end);
                    boolean res=visitStmt(stmt, nextBlock);
                    irBuilder.setBlock(nextBlock);
                     if(!nextBlock.hasNPredecessorsOrMore(1)){
                        nextBlock.removeFromFunc();
                        setScopeIndex(preScopeIndex);
                        return res;
                    }
                }
                //如果出现break和continue，那么当前结构和嵌套当前结构的一系列结构中一定有一个是while结构
                else if(stmt instanceof CompilerParser.BreakContext||stmt instanceof CompilerParser.ContinueContext||stmt instanceof CompilerParser.ReturnContext) {
                    if(stmt instanceof CompilerParser.BreakContext)
                        visitBreak();
                    else if(stmt instanceof CompilerParser.ReturnContext returnContext){
                        visitReturn(returnContext);
                        return true;
                    }
                    else
                        visitContinue();
                    //如果执行到return、break、语句，那么它一定是当前Block结构中的最后一句，那么后续代码就不用继续了
                    //就算不是最后一句，也应该不再扫描了，因为不可到达
                    return false;
                }
                else
                    visit(item);
                if(stmt instanceof CompilerParser.StmtBlockContext stmtBlock){
                    beforeStmtBlockStack.pollLast();
                    beforeCover=new HashMap<>(beforeCoverMap.pollLast());
                }
            }
            else{
                visit(item);
            }
        }
        BasicBlock block=irBuilder.getBlock();
        if(end==funcEndBlock&&block.getTerminator()==null&&end!=block&&block.hasNPredecessorsOrMore(1)){
            block.setTerminator(irBuilder.createBr(end));
        }
        //消去多余的块
        deleteRedundantBlock(nextBlock,end);
        setScopeIndex(preScopeIndex);
        return false;
    }

    public boolean visitStmt(CompilerParser.StmtContext ctx,BasicBlock nextBlock) {
        switch (ctx) {
            case CompilerParser.StmtBlockContext context -> {
                return visitStmtBlock(context, nextBlock);
            }
            case CompilerParser.IfElseContext context->visitIfElse(context, nextBlock);
            case CompilerParser.WhileContext context -> visitWhile(context, nextBlock);
            default->{
                switch (ctx) {
                    case CompilerParser.BreakContext breakContext -> visitBreak();
                    case CompilerParser.ContinueContext continueContext -> visitContinue();
                    case CompilerParser.ReturnContext context -> visitReturn(context);
                    default -> {
                        visit(ctx);
                        //只有一句表达式的时候我们需要设置跳转到下一个目标块，并对其入口ssa映射进行对应操作，为空浅拷贝，否则创建phinode
                        //和if(nextBlock!=whileEndBlock)类似
                        BasicBlock lastBlock=irBuilder.getBlock();
                        if(nextBlock!=whileEndBlock){
                            lastBlock.setTerminator(irBuilder.createBr(nextBlock));
                            irBuilder.setBlock(nextBlock);
                            //更新后继块信息
                            updateNextBlockSSA(nextBlock,lastBlock);
                        }
                        else{
                            lastBlock.setTerminator(irBuilder.createBr(whileJudgeBlock));
                            irBuilder.setBlock(whileJudgeBlock);
                            updateNextBlockSSA(whileJudgeBlock,lastBlock);
                        }

                    }
                }
            }
        }
        return false;
    }

    @Override
    public Value visitAssign(CompilerParser.AssignContext ctx) {
        String name=ctx.lVal().IDENT().getText();
        Value left=visitLVal(ctx.lVal());
        Ident ident=scope.getIdent(name);
        Value value=implicitTypeChange(getBaseType(ident.getType()),dereferenceGep(visitExp(ctx.exp(),function.getName(name),false),function.getName(name)));
        BasicBlock block=irBuilder.getBlock();
        if(!ident.isArray()&&!ident.getIsGlobal()&&(block.getSSA(name)!=null||ident.getAddress()==null||!(left instanceof Instruction))){
            block.addSSA(name,value);
        }
        else{
            irBuilder.createStore(value,left);
        }
        if(!block.hasAssign)
            block.hasAssign=true;
        return null;
    }

    @Override
    public Value visitReturn(CompilerParser.ReturnContext ctx) {
        //跳转到当前直接跳转到函数的出口块,如果有返回值的内容，br跳转指令需要携带返回值信息
        Instruction instruction=irBuilder.createBr(funcEndBlock);
        //有返回值的情况下需要携带返回值，以给出口块创建phiNode指令提供操作数
         if(ctx.exp()!=null){
            irBuilder.setInstruction(instruction);
            Value returnV=visitExp(ctx.exp(),null,false);
            //dereferenceGep的作用是如果returnV是个地址，那么将会取值
            BranchInst branchInst=(BranchInst) instruction;
            returnV=dereferenceGep(returnV,String.valueOf(function.getTempCounter()));
            branchInst.setValue(returnV);
        }
        irBuilder.getBlock().setTerminator(instruction);
        return null;
    }

    @Override
    public Value visitInside(CompilerParser.InsideContext ctx) {
        return visit(ctx.exp());
    }

    //第三个参数代表是否要降维，只有函数定义的参数和传参的时候需要降维
    public Value visitExp(CompilerParser.ExpContext ctx,String initialName,boolean needReduceDimension) {
        return visitAddExp(ctx.addExp(),initialName,needReduceDimension);
    }

    //需要降维处理的操作的时候，访问的一定是visitAddExpNoAdd规则，数组不能直接运算
    public Value visitAddExp(CompilerParser.AddExpContext ctx,String initialName,boolean needReduceDimension) {
        if(ctx instanceof CompilerParser.AddSubContext context)
            return visitAddSub(context, initialName);
        else
            return visitAddExpNoAdd((CompilerParser.AddExpNoAddContext) ctx, initialName,needReduceDimension);
    }

    public Value visitAddSub(CompilerParser.AddSubContext ctx,String initialName) {
        Value left=visitAddExp(ctx.l_value,null,false);
        Value right=visitMulExp(ctx.r_value,null,false);
        return getBinaryOperatorRes(left,right,ctx.op.getText(),initialName);
    }

    public Value visitAddExpNoAdd(CompilerParser.AddExpNoAddContext ctx,String initialName,boolean needReduceDimension) {
        return visitMulExp(ctx.mulExp(),initialName,needReduceDimension);
    }

    //需要降维处理的操作的时候，访问的一定是MulDivExpNoMulDiv规则，数组不能直接运算
    public Value visitMulExp(CompilerParser.MulExpContext ctx,String initialName,boolean needReduceDimension) {
        if(ctx instanceof CompilerParser.MulDivExpContext context)
            return visitMulDivExp(context,initialName);
        else
            return visitMulDivExpNoMulDiv((CompilerParser.MulDivExpNoMulDivContext)ctx,initialName,needReduceDimension);
    }

    public Value visitMulDivExp(CompilerParser.MulDivExpContext ctx,String initialName) {
        Value left=visitMulExp(ctx.l_value,null,false);
        Value right=visitUnaryExp(ctx.r_value,null,false);
        return getBinaryOperatorRes(left,right,ctx.op.getText(),initialName);
    }

    public Value visitMulDivExpNoMulDiv(CompilerParser.MulDivExpNoMulDivContext ctx,String initialName,boolean needReduceDimension) {
        return visitUnaryExp(ctx.unaryExp(),initialName,needReduceDimension);
    }

    //函数参数定义和传参的时候需要降维处理
    public Value visitPrimaryE(CompilerParser.PrimaryEContext ctx,String initialName,boolean needReduceDimension) {
        if(ctx.primaryExp() instanceof CompilerParser.InsideContext context)
            return visitInside(context,initialName);
        else if(ctx.primaryExp() instanceof CompilerParser.VarContext context){
            Value value=visit(ctx.primaryExp());
            Ident ident=scope.getIdent(context.lVal().IDENT().getText());
            if(ident.isArray()&&needReduceDimension&&((GetElementPtrInst)value).getTargetType() instanceof ArrayType){
                //如果是参数直接返回即可，因为数组参数本身就是降维过后的产物
                if(!ident.isArg()){
                    SmallVector<Value> indices=new SmallVector<>(1);
                    indices.add(iZero);
                    return irBuilder.createGep(((ArrayType)((GetElementPtrInst)value).getTargetType()).getContainedType(),value,indices,String.valueOf(function.getTempCounter()),true,false);
                }
            }
            return value;
        }
        else
            return visit(ctx.primaryExp());
    }

    public Value visitInside(CompilerParser.InsideContext ctx, String initialName){
        return visitExp(ctx.exp(),initialName,false);
    }

    //循环出口块会根据当前循环出口块的前驱的个数生成和调整phiNode
    public void visitBreak() {
        beforeCoverMap.offer(beforeCover);
        Map<String,Value> map=initSSAMapping(beforeWhileJudeBlock,irBuilder.getBlock(),true);
        beforeCoverMap.pollLast();
        //生成跳转指令到while的出口块
        Instruction instruction=irBuilder.createBr(whileEndBlock);
         irBuilder.getBlock().setTerminator(instruction);
        SmallVector<BasicBlock> vector=whileEndBlock.getAllPredecessors();
        if(vector.getSize()==1){
            whileEndBlock.initSSAMapping(map);
        }
        //出口块有多个前驱的时候创建或者更新PhiNode节点
        else{
            BasicBlock block=irBuilder.getBlock();
            irBuilder.setBlock(whileEndBlock);
            whileEndBlock.initSSAMapping(irBuilder,function,block,map);
        }
    }

    public void visitContinue() {
        //直接跳转到while循环的判断块
        Instruction instruction=irBuilder.createBr(whileJudgeBlock);
        irBuilder.getBlock().setTerminator(instruction);
        beforeCoverMap.offer(beforeCover);
        //修改循环判断块的PhiNode
        changWhileJudgePhiNode(true);
        beforeCoverMap.pollLast();
    }

    public void visitCond(CompilerParser.CondContext ctx, BasicBlock ifTrue, BasicBlock ifFalse) {
        visitLOrOrNot(ctx.lOrExp(),ifTrue,ifFalse);
    }

    //根据当前是否有“&&”来决定访问方式，决定cmp1&&cmp2的ir生成
    public void visitLAndOrNot(CompilerParser.LAndExpContext ctx, BasicBlock ifTrue,BasicBlock ifFalse) {
        //有&&的时候，判断成功需要判断下一个判断点，失败就失败
        if(ctx instanceof CompilerParser.LAndContext context){
            BasicBlock nextJudge=irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()),function,ifTrue);
            BasicBlock block=irBuilder.getBlock();
            nextJudge.initSSAMapping(irBuilder,function,block,block.getCurrentBlock());
            visitLAndOrNot(context.l_value,nextJudge,ifFalse);
            irBuilder.setBlock(nextJudge);
            Value value=visit(context.r_value);
            if(value instanceof Constant){
                createCondBr(value,ifTrue,ifFalse);
            }
            else{
                nextJudge.setTerminator(irBuilder.createBr(ifTrue,ifFalse,value));
                initCondSSA(nextJudge,ifTrue,ifFalse);
            }
        }
        else if(ctx instanceof CompilerParser.LAndNotAndContext context){
            Value value=visit(context.eqExp());
            BasicBlock block=irBuilder.getBlock();
            if(value instanceof Constant){
                createCondBr(value,ifTrue,ifFalse);
            }
            else{
                block.setTerminator(irBuilder.createBr(ifTrue,ifFalse,value));
                initCondSSA(block,ifTrue,ifFalse);
            }
        }
    }

    //根据当前有没有“||”决定如何访问节点，决定cmp1||cmp1的ir生成
    public void visitLOrOrNot(CompilerParser.LOrExpContext ctx,BasicBlock ifTrue,BasicBlock ifFalse) {
        //有||判断失败访问下一个判断条件，成功就成功
        if(ctx instanceof CompilerParser.LOrContext context){
            BasicBlock nextJudge=irBuilder.createBasicBlock(String.valueOf(function.getBlockCounter()),function,ifTrue);
            BasicBlock block=irBuilder.getBlock();
            nextJudge.initSSAMapping(irBuilder,function,block,block.getCurrentBlock());
            visitLOrOrNot(context.l_value,ifTrue,nextJudge);
            irBuilder.setBlock(nextJudge);
            visitLAndOrNot(context.r_value,ifTrue,ifFalse);
        }
        //无则取查看是否有“&&”
        else if(ctx instanceof CompilerParser.LOrNotOrContext context){
            visitLAndOrNot(context.lAndExp(),ifTrue,ifFalse);
        }
    }

    @Override
    public Value visitConstDef(CompilerParser.ConstDefContext ctx) {
        BasicBlock block=irBuilder.getBlock();
        String name=ctx.IDENT().getText();
        Ident ident=scope.getIdent(name);
        LLVMType type=getType(ident);
        ident.setIrTy(type);
        //检查变量遮蔽
        checkIfCover(block,name);
        if(ident.isArray()){
            Instruction address=irBuilder.createAlloca(function,type,function.getName(name));
            LLVMType baseType=getBaseType(ident.getType());
            if(ident.isBigArray())
                ident.setAddress(address);
            else
                block.addSSA(name,address);
            List<String> values=ident.getValues();
            List<Integer> dimensions=ident.getDimensionList();
            //获取初始索引
            SmallVector<Value> indices=getArrayInitialIndices(dimensions);
            for(int i=0;i<values.size();i++){
                getIndex(indices,i,dimensions);
                Instruction gep=irBuilder.createGep(type,address,indices,function.getName(name),false,false);
                ifNeedSetFunNAloca(gep);
                irBuilder.createStore(getInitialVal(baseType,values.get(i)),gep);
            }
        }
        else {
            //增加ssa常量版本
            block.addSSA(name,getInitialVal(type,ident.getValue()));
        }
        return null;
    }

    //诸逐个元素初始化数组
    public void visitInitVal(CompilerParser.InitValContext ctx,Ident ident,LLVMType baseType) {
        List<Integer> dimensionList=ident.getDimensionList();
        Value address=ident.isBigArray()?ident.getAddress():irBuilder.getBlock().getSSA(ident.getName());
        //全零数组初始化
        if(ctx.initVal()==null&&ctx.exp()==null||ctx.initVal().isEmpty()){
            Constant zero=baseType.isInteger()?iZero:fZero;
            SmallVector<Value> indices=new SmallVector<>(dimensionList.size()+1);
            indices.add(iZero);
            int initialSize=0;
            int groupSize=Tool.getGroupSize(dimensionList,0);
            for(int i=0,len=dimensionList.get(0);i<len;i++){
                initZeroArrayPart(address,dimensionList,0,indices,zero,initialSize);
                initialSize+=groupSize;
            }
            return;
        }
        //考虑如果多个零的话后续写ir循环来初始化，以及查看能否单个具体值的懒加载，但是得要存计算方式和当状态，需衡量
        //一维数组扁平初始化
        if(dimensionList.size()==1){
            LLVMType type=ident.getIrTy();
            List<CompilerParser.InitValContext> list=ctx.initVal();
            for(int i=0,len=list.size();i<len;i++){
                CompilerParser.InitValContext context=list.get(i);
                Value value=visitExp(context.exp(),null,false);
                SmallVector<Value> indices=new SmallVector<>(2);
                indices.add(iZero);
                indices.add(value);
                Instruction gep=irBuilder.createGep(type,address,indices,String.valueOf(function.getTempCounter()),false,false);
                ifNeedSetFunNAloca(gep);
                irBuilder.createStore(value,address);
            }
        }
        //二维数组特殊处理
        else if(dimensionList.size()==2){
            fillTwoDimensionsArray(ctx,ident);
        }
        else
            fillMoreDimensionsArray(ctx,ident);
    }

    @Override
    public Value visitMulDivExpNoMulDiv(CompilerParser.MulDivExpNoMulDivContext ctx) {
        if(ctx.unaryExp() instanceof CompilerParser.FunctionCallContext context)
            return visitFunctionCall(context,null);
        else if(ctx.unaryExp() instanceof CompilerParser.UnaryOperatorContext context)
            return visitUnaryOperator(context,null);
        else
            return visit(ctx.unaryExp());
    }

    //由于返回值类型只支持int,float还有void，因此如果函数有返回值，那么调用函数指令本身就是这个返回值
    public Value visitFunctionCall(CompilerParser.FunctionCallContext ctx,String initialName) {
        String functionName=ctx.IDENT().getText();
        Function callFunction=module.getFunction(functionName);
        if(callFunction==null){
            callFunction=initLibFunction(functionName);
            module.addLibFunction(functionName);
        }
        FunctionTb functionTb=symbolTable.getFunction(functionName);
        Instruction instruction;
        if(ctx.funcRParams()==null){
            instruction= irBuilder.createFunctionCall(callFunction,initialName==null?String.valueOf(function.getTempCounter()):function.getName(initialName));
            return instruction;
        }
        else {
            instruction=visitFuncRParams(ctx.funcRParams().exp(),functionTb.getParams(),callFunction,initialName==null?String.valueOf(function.getTempCounter()):function.getName(initialName));
        }
        ifNeedSetFunNAloca(instruction);
        return instruction;
    }

    @Override
    public Value visitEq(CompilerParser.EqContext ctx) {
        Value left=visit(ctx.l_value);
        Value right=visit(ctx.r_value);
        return getBinaryOperatorRes(left,right,ctx.op.getText(),null);
    }

    @Override
    public Value visitRel(CompilerParser.RelContext ctx) {
        Value left=visit(ctx.l_value);
        Value right=dereferenceGep(visitAddExp(ctx.r_value,null,false),String.valueOf(function.getTempCounter()));
        return getBinaryOperatorRes(left,right,ctx.op.getText(),null);
    }

    @Override
    public Value visitRelNotRel(CompilerParser.RelNotRelContext ctx) {
        return dereferenceGep(visitAddExp(ctx.addExp(),null,false),String.valueOf(function.getTempCounter()));
    }

    //函数传递数组参数和参数定义只可能访问到LVal规则
    public Value visitUnaryExp(CompilerParser.UnaryExpContext ctx,String initialName,boolean needReduceDimension) {
        if(ctx instanceof CompilerParser.FunctionCallContext context){
            return visitFunctionCall(context,initialName);
        }
        else if(ctx instanceof CompilerParser.PrimaryEContext context)
            return visitPrimaryE(context,initialName,needReduceDimension);
        else
            return visitUnaryOperator((CompilerParser.UnaryOperatorContext)ctx,initialName);
    }

    public Value visitUnaryOperator(CompilerParser.UnaryOperatorContext ctx,String initialName){
        Value value=visitUnaryExp(ctx.unaryExp(),initialName,false);
        return getUnaryOperatorRes(value,ctx.op.getText(),initialName==null?String.valueOf(function.getTempCounter()):function.getName(initialName));
    }

    public Instruction visitFuncRParams(List<CompilerParser.ExpContext> exps, ArrayList<Ident> argsTb, Function callFunction,String initialName) {
        //没有实参则传过来的exps会是空
        Instruction instruction;
        if(exps==null){
            instruction=irBuilder.createFunctionCall(callFunction,initialName==null?String.valueOf(function.getTempCounter()):initialName);
            ifNeedSetFunNAloca(instruction);
        }
        else{
            int size=exps.size();
            SmallVector<Value> args=new SmallVector<>(size);
            for(int i=0;i<size;i++){
                Value value=visitExp(exps.get(i),null,true);
                Ident arg=argsTb.get(i);
                //单值变量检查是不是数组，是的话需要调用load指令取值，数组会进行降维处理
                if(!arg.isArray()){
                    if(value.getType() instanceof PointerType pointerType){
                        LLVMType type;
                        if(value instanceof GetElementPtrInst gep)
                            type=gep.getTargetType();
                        else
                            type=pointerType.getPointType();
                        value=irBuilder.createLoad(type,value,String.valueOf(function.getTempCounter()));
                        ifNeedSetFunNAloca((Instruction) value);
                    }
                }
                args.add(value);
            }
            instruction=irBuilder.createFunctionCall(callFunction,args,initialName==null?String.valueOf(function.getTempCounter()):initialName);
        }
        return instruction;
    }

    /*
         返回值的情况：
            当使用的标识符是形参，且是一个基本类型的基础变量
            当使用的标识符是单值局部常量和单值局部变量的时候，返回的也是一个值，但是是代表表值的常量类或者说是代表值的指令
         其余的情况都是返回地址，也就是一个指针
         返回结果由调用者决定如何使用
    */
    @Override
    public Value visitLVal(CompilerParser.LValContext ctx) {
        String name=ctx.IDENT().getText();
        Ident ident=scope.getIdent(name);
        BasicBlock block=irBuilder.getBlock();
        List<CompilerParser.ExpContext> exps=ctx.exp();
        //当使用局部的变量是形参的时候，由于数组类型的实参实际上是一个数组降维处理后的指针，因此需要特殊处理
        //需要注意进入这里的形参都是在使用他，函数声明阶段已经对形参的类型进行了绑定
        if(ident.isArg()){
            Value v=block.getSSA(name);
            //使用的形参是数组的时候，形参数组实际上是一个指针，我们想要一个确定的地址需要根据索引生成对应的gep指令
            if(ident.isArray()){
                v=getArgArrayIndices(exps,v,name);
                ifNeedSetFunNAloca((Instruction) v);
            }
            return v;
        }
        //使用的是非形参的局部变量
        //注意当前标识符可能用法是作为一个实参，此时其实该对数组指针进行降维处理，但是当前方法并不处理此处的降维，而是由调用者处理
        else{
            if(ident.isArray()){
                SmallVector<Value> indices=getVisitArrayIndices(exps,0);
                Value address=ident.getIsGlobal()?ident.getAddress():(ident.isBigArray()?ident.getAddress():block.getSSA(name));
                Instruction instruction;
                instruction= irBuilder.createGep(((PointerType)address.getType()).getPointType(),address,indices,function.getName(name),false,false);
                ifNeedSetFunNAloca(instruction);
                return instruction;
            }
            else {
                if(ident.getIsGlobal()){
                    return module.getGlobalVariable(name);
                }
                else{
                    Value value=irBuilder.getBlock().getSSA(name) ;
                    //如果当前ssa映射表中没有值，可能是一个全局变量，因为符号表没有处理变量遮蔽的问题，后面的新定义的变量会覆盖旧的，如果是包裹当前作用域的作用域的值或者小变量数组，可以直接从表中获取，但是是其他全局变量常量的话，需要从全局标识符中找
                    if(value==null)
                        value=module.getGlobalVariable(name);
                    return value;
                }
            }
        }
    }

    @Override
    public Value visitNum(CompilerParser.NumContext ctx) {
        String value=ctx.getText();
        if(ctx.number() instanceof CompilerParser.FloatConstContext){
            float v;
            if(value.startsWith("-"))
                v=-Float.parseFloat(value.substring(1));
            else
                v=Float.parseFloat(value);
            return llvmContext.getConstFloat(32,v);
        }
        else{
            int v=geIntV(value);
            return llvmContext.getConstInt(32,v);
        }
    }
}

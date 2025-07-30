package ir.value.constant;

import ir.SmallVector;
import ir.type.LLVMType;
import ir.identity.Opcode;
import ir.value.instruction.Instruction;
import ir.value.instruction.change.CastInst;
import ir.value.Value;
import ir.identity.ValueType;
import ir.value.instruction.GetElementPtrInst;
import ir.identity.Compare;
//常量表达式基类
//ConstantExpr代表编译是可求值的常量表达式，因此它的子类类型信息subClassData的分类和指令instruction的opcode的分类枚举是一样的
//浮点算数运算不创建constant对象，编译器直接计算
//除了常量指针，type大多都是结果的LLVMType类型
public class ConstantExpr extends Constant {
    //type存的常量表达式结果类型,valueType是表达式类型的枚举
    ConstantExpr(LLVMType type, int valueType, Value[] values) {
        super(type, ValueType.ConstantExprVal, values.length);
        //存储子类信息
        setSubClassData(valueType);
        initOperand(values,0);
    }

//    Value handleOperandChangeImpl(Value from, Value to) {
//        Constant constant;
//        if(to instanceof Constant)
//            constant = (Constant) to;
//        else
//            throw new IllegalArgumentException("不能把非常量放在常量表达式中");
//        SmallVector<Constant> newOps = new SmallVector<Constant>();
//        int numberUpdate=0;
//        for(int i=0,end=getNumberUseOperate();i<end;i++){
//            Constant operand=(Constant) getOperand(i);
//            if(operand==from){
//                numberUpdate++;
//                operand=constant;
//            }
//            newOps.add(operand);
//        }
//        if(numberUpdate==0)
//            throw new IllegalArgumentException("当前常量表达式中没有指定的要被改变的常量");
//        ?
//    }

//    Constant getWithOperands(SmallVector<Constant> operands, LLVMType type, boolean onlyIfReduced, Type sourceType) {
//        return getWithOperandsInside(operands,type,onlyIfReduced,sourceType);
//    }
//
//    Constant getWithOperands(SmallVector<Constant> operands,LLVMType type,boolean onlyIfReduced) {
//        return getWithOperandsInside(operands,type,onlyIfReduced,null);
//    }

//    //比较常量聚合体中的对象是否相等
//    public boolean ConstantOperandsEqual(User user,SmallVector<Constant> operands) {
//        for(int i=0;i<user.getNumberUseOperate();i++){
//            if(user.getOperand(i)!=operands.getElement(i))
//                return false;
//        }
//        return true;
//    }

//    /*
//        onlyIfReduced用来确认当前函数的用途，
//            为true时时为了简化常量表达式，不能简化返回空
//            为false的时候代表无论是否简化，都会尝试创建新的常量表达式。
//     */
//    //创造一个新的常量表达式
//    Constant getWithOperandsInside(SmallVector<Constant> operands,LLVMType type,boolean onlyIfReduced,Type sourceType) {
//        if(operands.getSize()!=getNumberUseOperate())
//            throw new IllegalArgumentException("操作数数量不匹配");
//        //判断要生成的常量和当前常量是不是同一个常量
//        if(type!=getType()&&ConstantOperandsEqual(this,operands)){
//            return this;
//        }
//        LLVMType reducedType=onlyIfReduced?type:null;
//        switch (getOpcode()){
//            case AsmOpcode.Trunc:
//            case AsmOpcode.ZExt:
//            case AsmOpcode.SExt:
//            case AsmOpcode.IntToFP:
//            case AsmOpcode.FPTrunc:
//            case AsmOpcode.FPToInt:
//                return getCast(getOpcode(),operands.getElement(0),type,onlyIfReduced);
//            case AsmOpcode.GetElementPtr:
//                //类型检查，如果没有提供新的源类型，那么源类型就不改变，此时其基指针类型和原类型应该是相等的
//                if(sourceType==null&&operands.getElement(0).getType()!=getOperand(0).getType())
//                    throw new IllegalArgumentException("创建新的");
//                return getGetElementPtr(sourceType!=null?sourceType:);
//            case AsmOpcode.ICmp:
//            case AsmOpcode.FCmp:
//                return getCompare(?);
//            default:
//                if(numberUseOperate!=2)
//                    throw new IllegalArgumentException("必须是包含两个操作数");
//                return get(?);
//        }
//    }

    //用于创建或获取一个表示 GEP 操作的常量表达式
    /*
        onlyIfReduced代表的时期望简化类型，
            应用场景是：当调用者希望得到一个类型被简化（reduced）的常量表达式时，它会传入一个期望的简化类型
            （`OnlyIfReducedTy`）。如果 GEP 操作的结果类型（`ReqTy`）已经就是这个简化类型，
            那么就不需要再创建这个常量表达式了
            （因为已经ConstantPool 简化了，再创建就是多余的，可能已经有这个常量或者不需要创建）。
            反之，如果结果类型还没有被简化（即不等于`OnlyIfReducedTy`），那么就需要创建这个常量表达式。
    */
    public static Constant getGetElementPtr(LLVMType type,Constant constant,SmallVector<Value> vector,LLVMType onlyIfReduced) {
        if(type==null)
            throw new IllegalArgumentException("必须要有指定的类型");
        //此处后续可插入常量折叠的代码
        if(GetElementPtrInst.getIndexedType(constant.getType(),vector)==null)
            throw new IllegalArgumentException("索引非法");
        //resultType是指针PointerType类型,是基指针指向的类型
        LLVMType resultType=GetElementPtrInst.getIndexedType(constant.getType(),vector);
        return new GetElementPtrConstantExpr(type,constant,vector,resultType);
    }

    //创造二元表达式,onlyIfReduced惰性简化
    public static Constant get(int opcode, Constant[] constants) {
        if(!Instruction.isBinaryOp(opcode))
            throw new IllegalArgumentException("此方法只创建二元常量表达式");
        if(!isSupportedBinOp(opcode))
            throw new IllegalArgumentException("此二元操作符不能出现在常量表达式中");
        if(constants[0].getType()!=constants[1].getType())
            throw new IllegalArgumentException("二元表达式的两个操作数需要时同类型的");
        //此处课插入常量折叠代码
        return new ConstantExpr(constants[0].getType(),opcode,constants);
    }

    //生成比较常量表达式
    public Constant getCompare(int compare,Constant[] constants) {
        if(constants[0].getType()!=constants[1].getType())
            throw new IllegalArgumentException("操作符类型应该相同");
        return switch (compare) {
            case Compare.EQ, Compare.NEQ, Compare.SGT, Compare.SGE, Compare.SLT, Compare.SLE ->
                    getICmp(compare, constants);
            case Compare.FEQ, Compare.FNEQ, Compare.FSGT, Compare.FSGE, Compare.FSLT, Compare.FSLE ->
                    getFCmp(compare, constants);
            default -> throw new IllegalArgumentException("没有这种比较符号");
        };
    }

    //生成浮点常量比较表达式
    public static Constant getFCmp(int compare,Constant[] constants) {
        if(constants[0].getType()!=constants[1].getType())
            throw new IllegalArgumentException("比较需要两个操作数的类型相等");
        if(!isFPPredicate(compare))
            throw new IllegalArgumentException("此方法用于创建浮点常量比较表达式");
        //此处课插入常量折叠代码
        LLVMType resultType=constants[0].getType().getLlvmContext().getInt1();
        return new ConstantExpr(resultType,Opcode.FCmp,constants);
    }

    //生成整数类型常量比较表达式
    public static Constant getICmp(int compare,Constant[] constants) {
        if(constants[0].getType()!=constants[1].getType())
            throw new IllegalArgumentException("比较需要两个操作数的类型相等");
        if(!isIntPredicate(compare))
            throw new IllegalArgumentException("次方法用于创建整型常量比较表达式");
        //此处课插入常量折叠代码
        LLVMType resultType=constants[0].getType().getLlvmContext().getInt1();
        return new ConstantExpr(resultType,Opcode.ICmp,constants);
    }

    //专门用于创建特定类型转换的常量表达式
    public static Constant getCast(int oc,Constant constant,LLVMType type,boolean onlyIfReduced) {
        if(!Opcode.isCast(oc))
            throw new IllegalArgumentException("没有这个类型转换的操作码");
        if(!isSupportedCastOp(oc))
            throw new IllegalArgumentException("不支持把这个常量当成常量表达式");
        if(constant==null||type==null)
            throw new IllegalArgumentException("constant,type参数不能为空");
        if(!CastInst.castIsValid(constant,type,oc))
            throw new IllegalArgumentException("类型转换非法");
        switch (oc){
            case Opcode.Trunc -> {
                return getTrunc(constant,type,onlyIfReduced);
            }
            case Opcode.IntToPtr -> {
                return getIntToPtr(constant,type,onlyIfReduced);
            }
            case Opcode.PtrToInt -> {
                return getPtrToInt(constant,type,onlyIfReduced);
            }
            case Opcode.BitCast -> {
                return getBitCast(constant,type,onlyIfReduced);
            }
            default -> throw new IllegalArgumentException("非法类型转换枚举身份");
        }
    }

    //创造类型转换常量表达式表达式的实际的方法
    public static Constant getFoldedCast(int opcode,Constant constant,LLVMType type,boolean onlyIfReduced) {
        if(!type.isFirstClassType())
            throw new IllegalArgumentException("无法转换为聚合类型");
        //暂不实现常量折叠
        return new ConstantExpr(type,opcode,new Constant[]{constant});
    }

    //获取整型截断常量表达式
    public static Constant getTrunc(Constant constant,LLVMType type,boolean onlyIfReduced) {
        if(!(constant.getType().isInteger()&&type.isInteger()))
            throw new IllegalArgumentException("整型截断的操作数需要是整型");
        if(constant.getType().getBitNum()<=type.getBitNum())
            throw new IllegalArgumentException("整型截断源操作数位宽要大于目标操作数位宽");
        return getFoldedCast(Opcode.Trunc,constant,type,onlyIfReduced);
    }

    //获取指针转常量表达式
    public static Constant getPtrToInt(Constant constant,LLVMType type,boolean onlyIfReduced) {
        if(!constant.getType().isPointerType())
            throw new IllegalArgumentException("指针转整型指令源操作数类型不匹配，必须是指针类");
        if(!type.isInteger())
            throw new IllegalArgumentException("指针转整型指令目标类型错误,必须是整型类");
        return getFoldedCast(Opcode.PtrToInt,constant,type,onlyIfReduced);
    }

    //获取整型转指针常量表达式
    public static Constant getIntToPtr(Constant constant,LLVMType type,boolean onlyIfReduced) {
        if(!constant.getType().isInteger())
            throw new IllegalArgumentException("整型转指针指令源操作数类型不匹配，必须是整型类");
        if(!type.isPointerType())
            throw new IllegalArgumentException("整型转指针指令目标操作数类型不匹配，必须是指针类");
        return getFoldedCast(Opcode.IntToPtr,constant,type,onlyIfReduced);
    }

    public static Constant getBitCast(Constant constant,LLVMType type,boolean onlyIfReduced) {
        if(!CastInst.castIsValid(constant,type,Opcode.BitCast))
            throw new IllegalArgumentException("类型转换非法");
        if(constant.getType()==type)
            return constant;
        return getFoldedCast(Opcode.BitCast,constant,type,onlyIfReduced);
    }

    //获取value的具体子类型
    int getOpcode(){
        return getSubClassData();
    }

    //判断类型是否能直接作为常量表达式，否则必须立即折叠
    public static boolean isSupportedCastOp(int opcode) {
        return switch (opcode) {
            case Opcode.ZExt, Opcode.SExt, Opcode.FPTrunc, Opcode.FPExt, Opcode.FPToInt, Opcode.IntToFP -> false;
            case Opcode.Trunc,Opcode.BitCast,Opcode.IntToPtr,Opcode.PtrToInt -> true;
            default -> throw new IllegalArgumentException("参数必须是对应于switch中的某个case");
        };
    }

    //判断类型是否能作为二元表达式，只处理二元算术/位运算，不包括比较运算
    public static boolean isSupportedBinOp(int opcode) {
        return switch (opcode) {
            case Opcode.Add, Opcode.Sub, Opcode.Mul, Opcode.Shl, Opcode.Xor -> true;
            case Opcode.FAdd, Opcode.FSub, Opcode.FMUL, Opcode.Div, Opcode.FDiv, Opcode.Rem, Opcode.And, Opcode.Or,
                 Opcode.LShr, Opcode.AShr -> false;
            default -> throw new IllegalArgumentException("非法二元操作符");
        };
    }

    public static boolean isFPPredicate(int opcode) {
        return opcode>=Compare.FEQ&&opcode<=Compare.FSLE;
    }

    public static boolean isIntPredicate(int opcode) {
        return opcode>=Compare.EQ&&opcode<=Compare.SLE;
    }

    //创造加法指令
    public static Constant getAdd(Constant[] constants){
        return get(Opcode.Add,constants);
    }

    //创造减法常量表达式
    public static Constant getSub(Constant[] constants){
        return get(Opcode.Sub, constants);
    }

    //创建乘法表达式
    public static Constant getMul(Constant[] constants){
        return get(Opcode.Mul,constants);
    }

    //创建左移位指令
    public static Constant getShl(Constant[] constants){
        return get(Opcode.Shl,constants);
    }

    //创建异或指令
    public static Constant getXor(Constant[] constants){
        return get(Opcode.Xor,constants);
    }

    //取负操作
    public static Constant getNeg(Constant[] constants){
        LLVMType type = constants[0].getType();
        if(!type.isInteger())
            throw new IllegalArgumentException("常量表达式中的neg操作仅针对整型");
        return getSub(new Constant[]{type.getLlvmContext().getConstInt(type.getBitNum(),0),constants[0]});
    }

    //取反操作
    public static Constant getNot(Constant[] constants){
        LLVMType type = constants[0].getType();
        if(!type.isInteger())
            throw new IllegalArgumentException("常量表达式中的not操作仅针对整型");
        return get(Opcode.Xor,new Constant[]{constants[0],type.getLlvmContext().getConstInt(type.getBitNum(),-1)});
    }
}

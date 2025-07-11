package ir.value.instruction.change;

import ir.identity.Compare;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.Constant;
import ir.value.instruction.Instruction;
import ir.value.instruction.PHINode;
import ir.value.instruction.UnaryInstruction;
import ir.value.instruction.store.LoadInst;

//转换指令基类
public class CastInst extends UnaryInstruction {

    CastInst(LLVMType type, int iType, Value value, String name, Instruction insertBefore) {
        super(type,value,iType,name,insertBefore);
    }

    CastInst(LLVMType type, int iType, Value value, String name, BasicBlock insertAtEnd) {
        super(type,value,iType,name,insertAtEnd);
    }

    //创建类型转换指令的工厂方法，此方法将创造的指令插入到目标指令之前
    public static CastInst create(Value v,LLVMType type,int op,String name,Instruction insertBefore){
        return switch (op) {
            case Opcode.Trunc -> new TruncInst(v,type, name, insertBefore);
            case Opcode.ZExt -> new ZExtInst(v,type, name, insertBefore);
            case Opcode.SExt -> new SExtInst(v,type, name, insertBefore);
            case Opcode.FPToInt -> new FPToSIInst(v,type, name, insertBefore);
            case Opcode.IntToFP -> new IToFPInst( v,type, name, insertBefore);
            case Opcode.PtrToInt -> new PtrToIntInst(v, type, name, insertBefore);
            case Opcode.IntToPtr -> new IntToPtrInst(v, type, name, insertBefore);
            case Opcode.BitCast -> new BitCastInst(v, type, name, insertBefore);
            case Opcode.FPExt -> new FPExtInst(v,type, name, insertBefore);
            case Opcode.FPTrunc -> new FPTruncInst(v, type, name, insertBefore);
            default -> throw new IllegalArgumentException("非法的类型转换枚举");
        };
    }

    //创建类型转换指令的工厂方法，此方法将创造的指令加入到基本快的末尾
    public static CastInst create(Value v,LLVMType type,int op,String name,BasicBlock insertAtEnd){
        return switch (op) {
            case Opcode.Trunc -> new TruncInst(v,type, name, insertAtEnd);
            case Opcode.ZExt -> new ZExtInst(v,type,name,insertAtEnd);
            case Opcode.SExt -> new SExtInst(v,type, name, insertAtEnd);
            case Opcode.FPToInt -> new FPToSIInst(v,type, name, insertAtEnd);
            case Opcode.IntToFP -> new IToFPInst( v, type,name, insertAtEnd);
            case Opcode.PtrToInt -> new PtrToIntInst(v, type, name, insertAtEnd);
            case Opcode.IntToPtr -> new IntToPtrInst(v, type, name, insertAtEnd);
            case Opcode.BitCast -> new BitCastInst(v, type, name, insertAtEnd);
            case Opcode.FPExt -> new FPExtInst(v,type, name, insertAtEnd);
            case Opcode.FPTrunc -> new FPTruncInst(v, type, name, insertAtEnd);
            default -> throw new IllegalArgumentException("非法的类型转换枚举");
        };
    }

    //检查类型转换是否合法的具体实现方法
    public static boolean castIsValid(LLVMType source,LLVMType target,int opcode){
        if(!source.isFirstClassType()||!target.isFirstClassType()||
            source.isAggregateType()||target.isAggregateType())
            return false;
        int sourceBitNum=source.getBitNum();
        int targetBitNum=target.getBitNum();
        return switch (opcode) {
            //整数截断
            case Opcode.Trunc -> source.isInteger() && target.isInteger() && sourceBitNum > targetBitNum;
            //ZExt扩展整数，用于将位数小的整数变成位数大的，高位补零
            //Ext符号扩展整数，高位补充符号位
            case Opcode.ZExt, Opcode.SExt -> source.isInteger() && target.isInteger() && sourceBitNum < targetBitNum;
            //浮点截断
            case Opcode.FPTrunc->source.isFPOrDP()&&target.isFPOrDP() && sourceBitNum > targetBitNum;
            //浮点扩展
            case  Opcode.FPExt -> source.isFPOrDP()&&target.isFPOrDP() && sourceBitNum < targetBitNum;
            //整型转浮点
            case Opcode.IntToFP -> source.isInteger()  && target.isFloat();
            //浮点转整数
            case Opcode.FPToInt -> source.isFloat() && target.isInteger();
            case Opcode.BitCast -> {
                if (source.isPointerType() && target.isPointerType())
                    yield true;
                else if (!source.isPointerType() && !target.isPointerType())
                    yield sourceBitNum == targetBitNum;
                yield false;
            }
            case Opcode.PtrToInt -> source.isPointerType() && target.isInteger();
            case Opcode.IntToPtr -> source.isInteger() && target.isPointerType();
            default -> throw new IllegalArgumentException("没有编号为" + opcode + "类型转换");
        };
    }

    //检查类型转换是否合法
    public static boolean castIsValid(Value source, LLVMType target, int opcode){
        return castIsValid(source.type,target,opcode);
    }

    @Override
    public String printInform() {
        Value value=getOperand(0);
        if(value instanceof LoadInst||value instanceof PHINode)
            return "%"+getName()+" = "+ Compare.getOperate(getOpcode())+" "+value.getType().printInform()+" %"+value.getName()+" to "+getType().printInform();
        else
            return "%"+getName()+" = "+ Compare.getOperate(getOpcode())+" "+value.getType().printInform()+" "+value.printInform()+" to "+getType().printInform();
    }
}

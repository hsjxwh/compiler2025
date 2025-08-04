package ir.value.instruction.change;

import asm.*;
import asm.identity.AsmOpcode;
import ir.identity.Compare;
import ir.identity.Opcode;
import ir.type.LLVMType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.constant.Constant;
import ir.value.constant.ConstantFloat;
import ir.value.constant.ConstantInt;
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
//            case AsmOpcode.Trunc -> new TruncInst(v,type, name, insertBefore);
//            case AsmOpcode.ZExt -> new ZExtInst(v,type, name, insertBefore);
//            case AsmOpcode.SExt -> new SExtInst(v,type, name, insertBefore);
            case Opcode.FPToInt -> new FPToSIInst(v,type, name, insertBefore);
            case Opcode.IntToFP -> new IToFPInst( v,type, name, insertBefore);
//            case AsmOpcode.PtrToInt -> new PtrToIntInst(v, type, name, insertBefore);
//            case AsmOpcode.IntToPtr -> new IntToPtrInst(v, type, name, insertBefore);
//            case AsmOpcode.BitCast -> new BitCastInst(v, type, name, insertBefore);
//            case AsmOpcode.FPExt -> new FPExtInst(v,type, name, insertBefore);
//            case AsmOpcode.FPTrunc -> new FPTruncInst(v, type, name, insertBefore);
            default -> throw new IllegalArgumentException("非法的类型转换枚举");
        };
    }

    //创建类型转换指令的工厂方法，此方法将创造的指令加入到基本快的末尾
    public static CastInst create(Value v,LLVMType type,int op,String name,BasicBlock insertAtEnd){
        return switch (op) {
//            case AsmOpcode.Trunc -> new TruncInst(v,type, name, insertAtEnd);
//            case AsmOpcode.ZExt -> new ZExtInst(v,type,name,insertAtEnd);
//            case AsmOpcode.SExt -> new SExtInst(v,type, name, insertAtEnd);
//            case AsmOpcode.FPToInt -> new FPToSIInst(v,type, name, insertAtEnd);
            case Opcode.IntToFP -> new IToFPInst( v, type,name, insertAtEnd);
            case Opcode.PtrToInt -> new PtrToIntInst(v, type, name, insertAtEnd);
//            case AsmOpcode.IntToPtr -> new IntToPtrInst(v, type, name, insertAtEnd);
//            case AsmOpcode.BitCast -> new BitCastInst(v, type, name, insertAtEnd);
//            case AsmOpcode.FPExt -> new FPExtInst(v,type, name, insertAtEnd);
//            case AsmOpcode.FPTrunc -> new FPTruncInst(v, type, name, insertAtEnd);
            default -> throw new IllegalArgumentException("非法的类型转换枚举");
        };
    }

    @Override
    public void checkIfCanSimplify() {
        //获取的一定是一个常量
        Value value=getOperand(0);
        Value res;
        if(value instanceof Constant){
            if(value instanceof ConstantInt constantInt){
                if(getOpcode()==Opcode.IntToFP){
                    res=type.getLlvmContext().getConstFloat(32,constantInt.getValue());
                }
                else{
                    res=value;
                }
            }
            else{
                if(getOpcode()==Opcode.IntToFP){
                    res=value;
                }
                else{
                    res=type.getLlvmContext().getConstInt(32,(int)((ConstantFloat)value).getValue());
                }
            }
            //替换所有使用当前指令的值
            replaceAllUsesWith(res);
            removeInstruction();
        }
        else
            throw new IllegalArgumentException("替换之后的类型转换的值只能是一个整数");
    }

    //检查类型转换是否合法的具体实现方法
    public static boolean castIsValid(LLVMType source,LLVMType target,int opcode){
        if(!source.isFirstClassType()||!target.isFirstClassType()||
            source.isAggregateType()||target.isAggregateType())
            return false;
        int sourceBitNum=source.getBitNum();
        int targetBitNum=target.getBitNum();
        return switch (opcode) {
//            //整数截断
//            case AsmOpcode.Trunc -> source.isInteger() && target.isInteger() && sourceBitNum > targetBitNum;
//            //ZExt扩展整数，用于将位数小的整数变成位数大的，高位补零
//            //Ext符号扩展整数，高位补充符号位
//            case AsmOpcode.ZExt, AsmOpcode.SExt -> source.isInteger() && target.isInteger() && sourceBitNum < targetBitNum;
//            //浮点截断
//            case AsmOpcode.FPTrunc->source.isFPOrDP()&&target.isFPOrDP() && sourceBitNum > targetBitNum;
//            //浮点扩展
//            case  AsmOpcode.FPExt -> source.isFPOrDP()&&target.isFPOrDP() && sourceBitNum < targetBitNum;
            //整型转浮点
            case Opcode.IntToFP -> source.isInteger()  && target.isFloat();
            //浮点转整数
            case Opcode.FPToInt -> source.isFloat() && target.isInteger();
//            case AsmOpcode.BitCast -> {
//                if (source.isPointerType() && target.isPointerType())
//                    yield true;
//                else if (!source.isPointerType() && !target.isPointerType())
//                    yield sourceBitNum == targetBitNum;
//                yield false;
//            }
//            case AsmOpcode.PtrToInt -> source.isPointerType() && target.isInteger();
//            case AsmOpcode.IntToPtr -> source.isInteger() && target.isPointerType();
            default -> throw new IllegalArgumentException("没有编号为" + opcode + "类型转换");
        };
    }

    //检查类型转换是否合法
    public static boolean castIsValid(Value source, LLVMType target, int opcode){
        return castIsValid(source.type,target,opcode);
    }

    //类型转换指令的操作数需要存放在寄存器当中，所以当操作数是立即数的时候要执行相应的操作
    @Override
    public MachineInstruction asmGenerate(MachineFunction function, MachineBasicBlock block, MachineInstruction preInstruction) {
        MachineInstruction loadOperand=null;
        VirtualRegister storeOperand=null;
        //将要被转换的值
        Value value=getOperand(0);
        //原类型寄存器类型
        int sourceType=getOpcode()==Opcode.IntToFP?0:1;
        //目的寄存器类型
        int resType=getOpcode()==Opcode.IntToFP?1:0;
        //存储结果的寄存器
        VirtualRegister res=new VirtualRegister(function.getVirRegister(),resType,this);
        //将存放结果的寄存器作为当前指令的虚拟寄存器
        setVirtualRegister(res);
        //将映射关系加入到ssaMap中
        AsmGenerate.ssaMap.put(this,res);
        MachineInstruction instruction;
        Operand operand=Tool.getOperand(function,value);
        //操作数是立即数的话需要放到寄存器里面,后续分配到的寄存器可能是栈空间，此时也需要将栈空间的内容加载到寄存器当中，但这些都在生成汇编文件的第二部分配寄存器的时候操作
        if(operand instanceof Imm imm){
            if(imm.getConstant()!=null&&imm.getConstant().getVirtualRegister()!=null){
                storeOperand=imm.getConstant().getVirtualRegister();
            }
            else{
                storeOperand=new VirtualRegister(function.getVirRegister(),sourceType,value);
                loadOperand=Tool.loadImmToRegister(function,block,imm,storeOperand,preInstruction,true);
                preInstruction=loadOperand;
            }
            operand=storeOperand;
        }
        //创建类型转换指令
        instruction=new MachineInstruction(block,res, sourceType==0?AsmOpcode.fcvt_s_w:AsmOpcode.fcvt_w_s,operand);
        if(preInstruction!=null){
            preInstruction.setNextInstruction(instruction);
        }
        else{
            block.setFirstInstruction(instruction);
        }
        return instruction;
    }

    @Override
    public String printInform() {
        Value value=getOperand(0);
        if(value instanceof LoadInst||value instanceof PHINode)
            return "%"+getName()+" = "+ Opcode.getOperate(getOpcode())+" "+value.getType().printInform()+" %"+value.getName()+" to "+getType().printInform();
        else
            return "%"+getName()+" = "+ Opcode.getOperate(getOpcode())+" "+value.getType().printInform()+" "+value.printInform()+" to "+getType().printInform();
    }

    @Override
    public int getDataSize() {
        return 4;
    }
}

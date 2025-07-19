package ir.value.instruction;

import ir.SmallVector;
import ir.identity.Opcode;
import ir.type.ArrayType;
import ir.type.LLVMType;
import ir.type.PointerType;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.function.Argument;
import ir.value.instruction.store.LoadInst;

//GEP类型指令，计算一个内存地址，此GEP类型指令在函数体内，动态计算地址，索引可以是变量
public class GetElementPtrInst extends Instruction{
    //基指针指向的元素类型
    private LLVMType sourceType;
    //计算后指向的元素类型
    private LLVMType targetType;

    //复制构造函数，从现有的gep指令创建副本
    GetElementPtrInst(GetElementPtrInst copyGEP){
        super(copyGEP.getType(), Opcode.GetElementPtr, copyGEP.getNumberUseOperate());
        sourceType = copyGEP.getSourceType();
        targetType = copyGEP.getTargetType();
        copyOperand(copyGEP.getOperandsList());
        setSubClassData(copyGEP.getSubClassData());
    }

    /*
        构造函数：
            LLVMType type基指针指向的原始数据类型
            Value value,计算地址的基指针,其类型必须是一个指针类型 (PointerType)
            SmallVector<Value> vector， 用于计算地址偏移量的索引列表
            unsigned Values，操作数的数量
            String name，GEP指令的命名
    */

    GetElementPtrInst(LLVMType type, Value value, SmallVector<Value> vector, String name, Instruction insertBefore,boolean needReduceDimension,boolean isArg){
        //+1的原因是个数一个基指针加多个索引
        super(getGEPReturnType(value,needReduceDimension,isArg),Opcode.GetElementPtr,vector.getSize()+1,insertBefore);
        sourceType=type;
        targetType=getIndexedType(type, vector);
        init(value,vector,name);
    }

    GetElementPtrInst(LLVMType type, Value value, SmallVector<Value> vector, String name, BasicBlock block,boolean needReduceDimension,boolean isArg){
        super(getGEPReturnType(value,needReduceDimension,isArg),Opcode.GetElementPtr,1+vector.getSize(),block);
        sourceType=type;
        targetType=getIndexedType(type, vector);
        init(value,vector,name);
    }

//    GetElementPtrInst( Value value, SmallVector<Value> vector, String name, BasicBlock block){
//        super(getGEPReturnType(value),Opcode.GetElementPtr,vector.getSize(),block);
//        sourceType=((PointerType)value.getType()).getPointType();
//        targetType=getIndexedType(type, vector);
//        init(value,vector,name);
//    }

    //获取中条指令的返回值类型，gep指令必须返回指针类型
    public static LLVMType getGEPReturnType(Value value,boolean needReduceDimension,boolean isArg){
        LLVMType type = value.getType();
        if(needReduceDimension&&!isArg)
            if(value instanceof GetElementPtrInst getElementPtrInst){
                type=type.getLlvmContext().getPointerType(((ArrayType)getElementPtrInst.getTargetType()).getContainedType());
            }
            else if(value.getType() instanceof PointerType pointerType){
                LLVMType pointType=pointerType.getPointType();
                if(pointType instanceof ArrayType arrayType){
                    type=type.getLlvmContext().getPointerType(arrayType.getContainedType());
                }
                else
                    type=type.getLlvmContext().getPointerType(pointType);
            }
        if(!(type instanceof PointerType))
            throw new IllegalArgumentException("GEP指令的返回值需要是指针类类型");
        return type;
    }

    //计算在给定类型上连续应用索引后的最终类型
    public static LLVMType getIndexedType(LLVMType baseType,SmallVector<Value> indices){
        if(indices.isEmpty())
            return baseType;
        //第一个索引是对基指针的偏移，跳过
        //跳过的原因是传来的baseType是基指针偏移后的真正的类型
        for(int i=1;i<indices.getSize();i++){
            baseType=getTypeAtIndex(baseType);
            if(baseType==null)
                throw new IllegalArgumentException("索引维数错误");
        }
        return baseType;
    }

    //如果type是聚合类，如数组，返回她的元素的type，否则返回空
    public static LLVMType getTypeAtIndex(LLVMType type){
        if(type instanceof ArrayType arrayType){
            return arrayType.getContainedType();
        }
        return null;
    }

    void init(Value value,SmallVector<Value> vector,String name){
        initOperand(value,0);
        Value[] values=vector.getContains();
        initOperand(values,1);
        setName(name);
    }

    public static GetElementPtrInst create(LLVMType type,Value ptr,SmallVector<Value> vector,String name,Instruction insertBefore,boolean needReduceDimension,boolean isArg){
        return new GetElementPtrInst(type,ptr,vector,name,insertBefore,needReduceDimension, isArg);
    }

    public static GetElementPtrInst create(LLVMType type,Value ptr,SmallVector<Value> vector,String name,BasicBlock insertAtEnd,boolean needReduceDimension,boolean isArg){
        return new GetElementPtrInst(type,ptr,vector,name,insertAtEnd,needReduceDimension,isArg);
    }


    public LLVMType getSourceType() {
        return sourceType;
    }

    public LLVMType getTargetType() {
        return targetType;
    }

    @Override
    public String printInform() {
        Value value=getOperand(0);
        StringBuilder stringBuilder=new StringBuilder("%"+getName());
        stringBuilder.append(" = ").append(Opcode.getOperate(getOpcode())).append(" ").append(sourceType.printInform()).append(", ").append(getType().printInform()).append(" %").append(value.getName());
        for(int i=1;i<numberUseOperate;i++){
            if(i==1)
                stringBuilder.append(", ");
            value=getOperand(i);
            stringBuilder.append(value.getType().printInform());
            stringBuilder.append(" ");
            if(value instanceof Instruction)
                stringBuilder.append("%").append(value.getName());
            else
                stringBuilder.append(value.printInform());
            if(i!=numberUseOperate-1)
                stringBuilder.append(", ");
        }
        return stringBuilder.toString();
    }
}

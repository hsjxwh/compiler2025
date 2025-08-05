package asm;

import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.identity.Opcode;
import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.function.Argument;
import ir.value.function.Function;
import ir.value.instruction.Instruction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/*
    汇编生成无论是否优化都大体是分成三个阶段：
        （1）扫描ir，生成初代汇编，其中里面的操作数都是使用虚拟寄存器或者是标签或者是指令
        （2）扫描（1）生成的汇编，利用不同的算法对寄存器进行分配，得出需要的最小栈帧大小
        （3）根据（2）计算得出的栈帧大小来调整每条指令的偏移量
    但是优化的时候才会考虑指令重排序以及更加复杂的寄存器分配算法
 */
//汇编生成的内部操作
public class AsmGenerate {
    Distribute distribute;
    public static PhysicRegisterPool pool;
    //一个函数当中的ssa值的存储位置
    public static Map<Value,VirtualRegister> ssaMap=new HashMap<>();
    MachineFunction head=null;
    boolean optimize=false;
    public AsmGenerate(boolean optimize) {
        pool=new PhysicRegisterPool();
        distribute=new Distribute();
        this.optimize=optimize;
    }

    //进入新函数的时候把函数信息重置
    public void init(){
        ssaMap.clear();
        Distribute.distribute.clear();
        distribute.protectedRegisters.clear();
        distribute.smallestScoreFValue=null;
        distribute.smallestScoreIValue=null;
        distribute.freeFRegister.clear();
        distribute.freeIRegister.clear();
    }

    //初始化参数
    public void initFuncArg(Function function,MachineFunction func){
        ArrayList<Argument> args=function.getArgs();
        PhysicRegister fp=AsmGenerate.pool.get(Register.s0);
        if(args!=null){
            for(Argument arg:args){
                //有寄存器id的时候说明是放在参数寄存器当中的
                VirtualRegister virtualRegister;
                if(arg.getRegisterId()!=-1){
                    virtualRegister=new VirtualRegister(func.getVirRegister(),Tool.getRegisterType(arg.type),AsmGenerate.pool.get(arg.getRegisterId()),arg );
                    Distribute.distribute.put(arg.getRegisterId(),virtualRegister);
                }
                else{
                    //因为fp前一块8字节的空间存了ra，所以需要+8
                    virtualRegister=new VirtualRegister(func.getVirRegister(),Tool.getRegisterType(arg.type),fp,arg.getStackOffsetOrderIndex()*8+8,arg);
                }
                //设置标签以确保第二部和第三步的时候不哟啊调整她的偏移，因为fp前一块属于当前函数的栈帧只存了一个返回地址ra，其余更高的地址都是调用者的栈帧空间的
                virtualRegister.isArg=true;
                arg.setVirtualRegister(virtualRegister);
            }
        }
    }

    public MachineFunction step1(Function irFunc,BasicBlock irBlock) {
        String funcName=irFunc.getName();
        MachineFunction func=new MachineFunction(funcName,irFunc.getIRegisterNum(),irFunc.getFRegisterNum());
        initFuncArg(irFunc,func);
        MachineBasicBlock preBlock=null;
        MachineInstruction preInstruction=null;
        while (irBlock != null) {
            MachineBasicBlock block=irBlock.getMachineBasicBlock();
            if(block==null){
                block=new MachineBasicBlock(func,".L"+irBlock.getName()+"_"+funcName);
            }
            irBlock.setMachineBasicBlock(block);
            if(preBlock!=null){
                preBlock.nextBlock=block;
                block.preBlock=preBlock;
            }
            if(func.getEntry()==null) {
                func.setEntry(block);
                //栈帧大小待定，等整个函数确定之后再回来修改值，生成的过程可能需要插入保存保护寄存器的值的指令
                PhysicRegister sp=pool.get(Register.sp);
                PhysicRegister fp=pool.get(Register.s0);
                block.firstInstruction=new MachineInstruction(block,sp, AsmOpcode.addi,sp,null);
                //存储返回地址,以sp为基址的偏移量第三次扫描是会加上栈帧大小
                MachineInstruction storeRa=new MachineInstruction(block,null,AsmOpcode.sd,pool.get(Register.ra),new VirtualRegister(func.getVirRegister(),0,sp,-8,null));
                //存储旧的帧指针
                MachineInstruction storeFp=new MachineInstruction(block,null,AsmOpcode.sd,fp,new VirtualRegister(func.getVirRegister(),0,sp,-16,null));
                //函数栈帧指向存放旧的栈帧（调用者）的位置,后续需要调整，因为在当前的编译器中，每个fp指向的都是旧栈帧，也就是存放调用者栈帧的时候
                //因此后续如果函数使用了保护寄存器，那么需要在updateFp的后面插入保存保护寄存器的内容到对应的栈空间的指令
                MachineInstruction updateFp=new MachineInstruction(block,fp,AsmOpcode.addi,sp,ImmPool.getImm(-16));
                //由于后续需要插入保存保护寄存器内容的值，因此需要保存这条指令
                func.setUpdateFp(storeFp);
                block.firstInstruction.setNextInstruction(storeRa);
                storeRa.setNextInstruction(storeFp);
                storeFp.setNextInstruction(updateFp);
                preInstruction=updateFp;
                VirtualRegister.init();
            }
            else if(irBlock.getMachineBasicBlock()!=null){
                MachineInstruction instruction=irBlock.getMachineBasicBlock().getFirstInstruction();
                if(instruction!=null){
                    while(instruction.nextInstruction!=null)
                        instruction=instruction.nextInstruction;
                    preInstruction=instruction;
                }
            }
            Instruction irInstruction=irBlock.getHead();
            while (irInstruction != null) {
                MachineInstruction instruction=irInstruction.asmGenerate(func,block,preInstruction);
                if(instruction!=null)
                    preInstruction=instruction;
                irInstruction=irInstruction.getNextInstruction();
                if(irInstruction==null){
                    MachineInstruction end=block.getEndInstruction();
                    if(end!=null&&end!=instruction&&end!=preInstruction)
                        block.setEndInstruction(instruction==null?preInstruction:instruction);
                    block.setEndInstruction(instruction==null?preInstruction:instruction);
                }
            }
            preBlock=block;
            irBlock=irBlock.nextBlock;
            preInstruction=null;
        }
        if(head==null){
            head=func;
        }
        return func;
    }

    //分配寄存器并设置栈帧大小
    public void step2(MachineFunction function,boolean optimize) {
        distribute.distribute(function);
    }

    public void step3(MachineFunction function) {
        //当是第二条结果是sp的指令的时候，这个时候应该用加法，因为是恢复sp
        int adjustSp=0;
        MachineBasicBlock block=function.entry;
        //所有标志了需要在第三阶段改变的以fp为基址的偏移都要减去当前保存保护寄存器所使用的栈空间和保存旧栈帧的栈空间
        int fpShouldAdd=-8*function.protectedRegisters.size()-8;
        //所有基于sp进行操作的指令偏移都需要加上栈帧大小，因为调用者sp-栈帧大小才是被调用函数也就是当前函数的sp指向的位置，sp指向的是栈帧空间最低地址，因此实际上应当计算正偏移，之前是只记录了栈帧大小应当减去的数字
        int spShouldAdd=function.stackSize;
        Imm minusStackSize=ImmPool.getImm(-spShouldAdd);
        Imm stackSize=ImmPool.getImm(spShouldAdd);
        PhysicRegister sp=pool.get(Register.sp);
        PhysicRegister fp=pool.get(Register.s0);
        PhysicRegister t6=AsmGenerate.pool.get(Register.t6);
        while (block != null) {
            MachineInstruction instruction=block.firstInstruction;
            while(instruction!=null){
                if(instruction.getOpcode()==AsmOpcode.addi&&instruction.operand1.operand==sp){
                    //调整sp的指令
                    if(((PhysicRegister)instruction.res.operand).id==sp.id){
                        if(adjustSp==0&&Tool.immCanUse(Opcode.Sub,stackSize)||adjustSp==1&&Tool.immCanUse(Opcode.Add,stackSize)){
                            if(instruction.operand2!=null){
                                instruction.operand2.removeUserFromList();
                            }
                            instruction.operand2=new Use(instruction,adjustSp==0?minusStackSize:stackSize);
                        }
                        else{
                            MachineInstruction loadImm=new MachineInstruction(block,null,AsmOpcode.li,t6,adjustSp==0?minusStackSize:stackSize);
                            instruction.setOpcode(AsmOpcode.add);
                            if(instruction.operand2!=null){
                                instruction.operand2.removeUserFromList();
                            }
                            instruction.operand2=new Use(instruction,t6);
                            instruction.insertPreInstruction(loadImm);
                        }
                        adjustSp=1;
                    }
                    //调整fp的的值
                    else{
                        Imm imm=(Imm)instruction.operand2.operand;
                        Imm immRes=ImmPool.getImm(imm.iValue+spShouldAdd);
                        if(Tool.immCanUse(Opcode.Add,immRes)){
                            instruction.operand2=new Use(instruction,immRes);
                        }
                        else{
                            MachineInstruction loadImm=new MachineInstruction(block,null,AsmOpcode.li,t6,immRes);
                            instruction.setOpcode(AsmOpcode.add);
                            if(instruction.operand2!=null){
                                instruction.operand2.removeUserFromList();
                            }
                            instruction.operand2=new Use(instruction,t6);
                            instruction.insertPreInstruction(loadImm);
                        }
                    }
                    instruction=instruction.nextInstruction;
                    continue;
                }
                if(instruction.operand1!=null){
                    if(instruction.operand1.operand instanceof VirtualRegister virtualRegister&&virtualRegister.stackPosition!=0&&(Tool.useSpaceIsStackSpace(virtualRegister)||!virtualRegister.isAboutGlobalIdent)){
                        if(!virtualRegister.isArg)
                            updateOffsetFp(function,block,instruction,virtualRegister,fpShouldAdd, Distribute.ValueNeedSpace.operand1);
                        else
                            updateOffsetFp(function,block,instruction,virtualRegister,0, Distribute.ValueNeedSpace.operand1);
                    }
                }
                if(instruction.operand2!=null){
                    if(instruction.operand2.operand instanceof VirtualRegister virtualRegister){
                        if(!virtualRegister.isArg){
                            if(virtualRegister.getPhysicRegister()==sp){
                                updateOffsetSp(block,instruction,t6,virtualRegister,spShouldAdd);
                            }
                            else if(Tool.useSpaceIsStackSpace(virtualRegister)||!virtualRegister.isAboutGlobalIdent){
                                if(!virtualRegister.saveTheRegisterArgUse || virtualRegister.needAdjustAddress){
                                    updateOffsetFp(function,block,instruction,virtualRegister,fpShouldAdd, Distribute.ValueNeedSpace.operand2);
                                    if(virtualRegister.saveTheRegisterArgUse)
                                        virtualRegister.needAdjustAddress=false;
                                }
                            }
                        }
                        else{
                            updateOffsetFp(function,block,instruction,virtualRegister,0, Distribute.ValueNeedSpace.operand2);
                        }
                    }
                }
                if(instruction.res!=null){
                    if(instruction.res.operand instanceof VirtualRegister virtualRegister&&Tool.useSpaceIsStackSpace(virtualRegister)){
                        updateOffsetFp(function,block,instruction,virtualRegister,fpShouldAdd, Distribute.ValueNeedSpace.res);
                    }
                }
                instruction=instruction.nextInstruction;
            }
            block=block.nextBlock;
        }
    }

    /*需要注意使用的临时寄存器不应该是当前指令使用的虚拟寄存器
        出现的情况
        （1）在res的位置出现，但是因为结果在所有指令都，一定是寄存器类型，此时他的下一条指令肯定是将寄存器的值加载到栈空间，而这条将寄存器的值加载到栈空间的指令就是可能会进入当前方法的地方，
                需要在这条指令后方插入恢复寄存器的值的指令
        （2）在operand1的位置出现，但是第一个操作数也一定是寄存器类型，此时他的上一条指令一定是将这个栈空间的值加载到寄存器，而这条将这个栈空间的值加载到寄存器就是进入当前指令的方法
                需要在当前指令之后插入恢复寄存器的值的指令
        （3）在operand2的位置出现，此时他可能是要用栈空间（比图lw，sw），此时需要在当前指令前方插入加载偏移指令，在当前指令之后插入恢复寄存器的值的指令，也有可能跟情况二一样，
     */
    public void updateOffsetFp(MachineFunction function,MachineBasicBlock block,MachineInstruction instruction,VirtualRegister virtualRegister,int fpShouldAdd,int position){
        if(virtualRegister.isPhi&&virtualRegister.step3PhiHasJudge)
            return;
        Imm imm=ImmPool.getImm(fpShouldAdd+virtualRegister.stackPosition);
        if(Tool.immCanUse(Opcode.Add,imm)){
            virtualRegister.stackPosition+=fpShouldAdd;
        }
        //超出立即数的范围的时候需要先将立即数加载到一个临时寄存器，然后加上fp的地址，最后从这个寄存器的地址偏移为0的地方取数据或者存储数据
        //注意此时临时寄存器可能有使用者，有的话需要用之前预留的空间来存放值
        else{
            //存放临时寄存器内容的栈空间基址相对于fp的偏移
            int offset;
            //临时寄存器编号
            int tmpRegisterId;
            //判断临时寄存器是否有值
            boolean needStoreTmpRegisterV;
            //要修改的位置的use
            Use use;
            switch (position){
                case Distribute.ValueNeedSpace.operand1 :
                    offset=fpShouldAdd+8;
                    tmpRegisterId=Register.t5;
                    needStoreTmpRegisterV=Distribute.distribute.containsKey(tmpRegisterId);
                    use=instruction.operand1;
                    break;
                case Distribute.ValueNeedSpace.operand2 :
                    offset=fpShouldAdd+2*8;
                    tmpRegisterId=Register.t4;
                    needStoreTmpRegisterV=Distribute.distribute.containsKey(tmpRegisterId);
                    use=instruction.operand2;
                    break;
                case Distribute.ValueNeedSpace.res :
                    offset=fpShouldAdd+3*8;
                    tmpRegisterId=Register.t3;
                    needStoreTmpRegisterV=Distribute.distribute.containsKey(tmpRegisterId);
                    use=instruction.res;
                    break;
                default :
                    throw new IllegalStateException("Unexpected value: " + position);
            }
            VirtualRegister tmp=new VirtualRegister(function.getVirRegister(),0,pool.get(tmpRegisterId),0,null);
            //保存原来的值的栈空间
            VirtualRegister storeStackSpace=null;
            if(needStoreTmpRegisterV){
                storeStackSpace=new VirtualRegister(function.getVirRegister(),0,pool.get(Register.s0),offset, Distribute.distribute.get(tmpRegisterId).value);
                //保存原来的值
                MachineInstruction storeTmpRegisterV=new MachineInstruction(block,null,AsmOpcode.sd,tmp,storeStackSpace);
                instruction.insertPreInstruction(storeTmpRegisterV);
            }
            //将偏移的立即数放到寄存器当中
            MachineInstruction getAddress=new MachineInstruction(block,null,AsmOpcode.li,tmp,imm);
            instruction.insertPreInstruction(getAddress);
            //加上fp指针的地址
            getAddress=new MachineInstruction(block,tmp,AsmOpcode.add,tmp,pool.get(Register.s0));
            instruction.insertPreInstruction(getAddress);
            instruction.changeData(tmp,use,position);
            if(needStoreTmpRegisterV){
                //恢复临时寄存器原来的值
                MachineInstruction restoreTmpRegisterV=new MachineInstruction(block,null,AsmOpcode.ld,tmp,storeStackSpace);
                instruction.insertNextInstruction(restoreTmpRegisterV);
                if(instruction.nextInstruction==null)
                    block.setEndInstruction(instruction);
            }
        }
        if(virtualRegister.isPhi)
            virtualRegister.step3PhiHasJudge=true;
    }

    //更新fp指向的空间
    public void updateOffsetSp(MachineBasicBlock block,MachineInstruction instruction,PhysicRegister t6,VirtualRegister virtualRegister,int stackSize){
        if(Tool.immCanUse(Opcode.Add,ImmPool.getImm(stackSize+virtualRegister.stackPosition))){
            virtualRegister.stackPosition+=stackSize;
        }
        else{
            MachineInstruction getAddress=new MachineInstruction(block,null,AsmOpcode.li,t6,ImmPool.getImm(stackSize));
            instruction.insertPreInstruction(getAddress);
            virtualRegister.physicRegister=t6;
        }
    }

    public MachineFunction generateFuncAsm(Function irFunc) {
        init();
        //首先扫描生成基本函数
        MachineFunction function=step1(irFunc,irFunc.getHead());
        //分配寄存器并设置栈帧大小
        step2(function,optimize);
        //调整偏移量，因为此时确定了栈帧，而且有可能使用了保护寄存器
        step3(function);
        return function;
    }
}

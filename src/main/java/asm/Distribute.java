package asm;

import asm.identity.AsmOpcode;
import asm.identity.Register;
import ir.value.Value;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

//未优化的寄存器分配
public class Distribute {
    //实际寄存器编号及使用它的虚拟寄存器
    public static HashMap<Integer,VirtualRegister> distribute=new HashMap<>();
    //使用过的保护寄存器
    HashSet<Integer> protectedRegisters=new HashSet<>();
    //目前使用了整数寄存器的所有值中，抢占寄存器优先系数最低的一个值
    VirtualRegister smallestScoreIValue=null;
    //目前使用了浮点寄存器的所有值中，抢占寄存器优先系数最低的一个值
    VirtualRegister smallestScoreFValue=null;
    //分配栈空间统一采用fp为基地址
    PhysicRegister fp=AsmGenerate.pool.get(Register.s0);
    //自由的整数寄存器
    HashSet<Integer> freeIRegister=new HashSet<>();
    //自由的浮点寄存器
    HashSet<Integer> freeFRegister=new HashSet<>();
    final static HashSet<Integer> shouldSaveBeforeCall=new HashSet<>();
    MachineFunction function;
    //当前指令是否已经有操作数是否使用了专们用来操作栈空间数据的真实寄存器t6、ft1、ft11
    boolean useTmp =false;
    //遍历到当前位置的时候的栈顶位置的偏移的绝对值，也就是当前使用的所有栈空间的最低地址的基于fp的偏移的绝对值
    private int stackTop =0;
    //当当前要使用的参数寄存器已经在使用的时候，我们需要保存他的值，而在调用完函数之后需要恢复他的值
    MachineInstruction shouldInsertAfter =null;
    //初始化空闲寄存器
    public void init(MachineFunction function){
        for(int i=0;i<Register.t6;i++){
            if(Register.canUse(i,function))
                freeIRegister.add(i);
        }
        for(int i=Register.ft0;i<=Register.ft11;i++){
            if(Register.canUse(i,function))
                freeFRegister.add(i);
        }
    }

    static {
        for(int i=Register.t0;i<=Register.t2;i++)
            shouldSaveBeforeCall.add(i);
        for(int i=Register.t3;i<=Register.t5;i++)
            shouldSaveBeforeCall.add(i);
        for(int i=Register.ft0;i<=Register.ft7;i++)
            shouldSaveBeforeCall.add(i);
        for(int j=Register.ft8;j<=Register.ft9;j++)
            shouldSaveBeforeCall.add(j);
        for(int i=Register.a0;i<=Register.a7;i++)
            shouldSaveBeforeCall.add(i);
        for(int i=Register.fa0;i<=Register.fa7;i++)
            shouldSaveBeforeCall.add(i);
    }

    //调用函数前使用，将目前所有在使用的临时寄存器的值保存，t6、ft11、ft10,以及所有在使用的参数寄存器的值保存
    void saveAllTempAndAReg(MachineBasicBlock block, MachineInstruction instruction){
        PhysicRegister fp=AsmGenerate.pool.get(Register.s0);
        for(int id:shouldSaveBeforeCall){
            if(!freeFRegister.contains(id)&&!freeIRegister.contains(id)) {
                PhysicRegister p=AsmGenerate.pool.get(id);
                VirtualRegister should=distribute.get(id);
                if(should==null)
                    throw new RuntimeException("Register "+id+" not found");
                int size=should.value.getDataSize();
                if(size==0)
                    throw new RuntimeException("size不应该为0");
                VirtualRegister savePlace=new VirtualRegister(function.getVirRegister(),should.getType(),fp,-stackTop,null);
                p.setSavePlace(savePlace);
                MachineInstruction save;
                if(should.getType()==0){
                    if(size==4) {
                        save = new MachineInstruction(block, null, AsmOpcode.sw, should, savePlace);
                        stackTop+=4;
                    }
                    else{
                        if(stackTop%8!=0){
                            stackTop+=8-(stackTop%8);
                            savePlace.setStackPosition(-stackTop);
                        }
                        save=new MachineInstruction(block,null,AsmOpcode.sd,should,savePlace);
                        stackTop+=8;
                    }
                }
                else{
                    save=new MachineInstruction(block,null,AsmOpcode.fsw,should,savePlace);
                    stackTop+=4;
                }
                savePlace.saveTheRegisterArgUse =true;
                savePlace.needAdjustAddress=true;
                instruction.insertPreInstruction(save);
            }
        }
    }

    void loadAllTempRegOrAndReg(MachineBasicBlock block, MachineInstruction instruction){
        for(int id:shouldSaveBeforeCall){
            if(!freeFRegister.contains(id)&&!freeIRegister.contains(id)) {
                PhysicRegister p=AsmGenerate.pool.get(id);
                VirtualRegister should=distribute.get(id);
                if(should==null)
                    throw new RuntimeException("Register "+id+" not found");
                int size=should.value.getDataSize();
                if(size==0)
                    throw new RuntimeException("size不应该为0");
                VirtualRegister savePlace=p.getSavePlace();
                p.setSavePlace(null);
                MachineInstruction load;
                if(should.getType()==0){
                    if(size==4)
                        load=new MachineInstruction(block,null,AsmOpcode.lw,should,savePlace);
                    else{
                        load=new MachineInstruction(block,null,AsmOpcode.ld,should,savePlace);
                    }
                }
                else{
                    load=new MachineInstruction(block,null,AsmOpcode.flw,should,savePlace);
                }
                instruction.insertNextInstruction(load);
            }
        }
    }

    //分配寄存器
    public void distribute(MachineFunction function) {
        init(function);
        //固定留出24字节，0-7，8-15，16-23的栈空间来处理因为栈空间基址偏移过大而需要临时寄存器来存基址，但是临时寄存器已经被使用的情况(注意这个位置是基于保存号对应的保护寄存器之后的能使用的空间)
        stackTop =24;
        this.function=function;
        protectedRegisters.clear();
        MachineBasicBlock block=function.getEntry();
        //遍历块的所有指令，给所有未分配虚拟寄存器分配栈空间、寄存器空间
        while(block!=null){
            MachineInstruction instruction=block.getFirstInstruction();
            //第一条指令不为空则直接遍历
            if(instruction!=null)
                while(instruction!=null){
                    useTmp =false;
                    distribute(block,instruction);
                    instruction=instruction.nextInstruction;
                }
            //为空的话有可能是当前块指令为空，但是有phiNode数据来源是当前块，此时会把指令插入到结尾
            else{
                instruction=block.getEndInstruction();
                while(instruction!=null){
                    useTmp =false;
                    distribute(block,instruction);
                    if(instruction.preInstruction==null)
                        block.setFirstInstruction(instruction);
                    instruction=instruction.preInstruction;
                }
            }
            block=block.nextBlock;
        }
        //因为已经用了两块空间2*8，第三块空间基址偏移应该是-24，因为是基于sp保存的
        int offset=-24;
        PhysicRegister sp=AsmGenerate.pool.get(Register.sp);
        //使用了保护寄存器的话，需要在函数的开头保存保护寄存器的数据，将指令插入到调整fp指向位置的后方，还需要在将fp恢复成调用者的栈帧指令之前，插入将保存寄存器的数据恢复的指令
        for(Integer integer:protectedRegisters){
            int registerType=Register.isInteger(integer)?0:1;
            //保存保护寄存器内栈空间，需要根据他生成保存保护寄存器内容到栈空间的指令，还有从栈空间加载内容数保护寄存器的指令
            MachineInstruction storeProtectedRegisterToStackSpace=new MachineInstruction(block,null,registerType==0?AsmOpcode.sd:AsmOpcode.fsd,AsmGenerate.pool.get(integer),new VirtualRegister(function.getVirRegister(),registerType,sp,offset,null));
            storeProtectedRegisterToStackSpace.setNeedAdjustAtStep3(false);
            //将保存保护寄存器内容的指令插入到调整栈帧指令零的厚岩棉
            function.updateFp.insertNextInstruction(storeProtectedRegisterToStackSpace);
            MachineInstruction restoreProtectedRegisterV=new MachineInstruction(block,null,registerType==0?AsmOpcode.ld:AsmOpcode.fld,AsmGenerate.pool.get(integer),new VirtualRegister(function.getVirRegister(),registerType,sp,offset,null));
            restoreProtectedRegisterV.setNeedAdjustAtStep3(false);
            function.restoreFp.insertPreInstruction(restoreProtectedRegisterV);
            offset-=8;
        }
        //加上存储进入函数是保护寄存器内容的栈空间
        stackTop +=8*protectedRegisters.size();
        //加上保存返回地址和旧栈帧的
        stackTop +=2*8;
        if(stackTop%16!=0){
            stackTop=(stackTop/16+1)*16;
        }
        function.stackSize=stackTop;
        function.protectedRegisters=new HashSet<>(protectedRegisters);
    }

//    //检查当前使用的参数寄存器的值是否已经使用，已经使用了的话，我们需要保存他的值，并在调用函数指令或者保存调用函数指令之后恢复值
//    public void checkIfShouldSaveARegister(MachineBasicBlock block,MachineInstruction instruction){
//        VirtualRegister virtualRegister=(VirtualRegister)instruction.operand1.operand;
//        int usePhysicRegisterId=virtualRegister.getPhysicRegister().id;
//        if(!freeFRegister.contains(usePhysicRegisterId)&&!freeIRegister.contains(usePhysicRegisterId)) {
//            VirtualRegister physicRegisterUser=distribute.get(usePhysicRegisterId);
//            Value value=physicRegisterUser.value;
//            int size=value.getDataSize();
//            if(size==0)
//                throw new IllegalArgumentException("size不能为0");
//            if(stackTop%size!=0){
//                stackTop+=size-stackTop%size;
//            }
//            VirtualRegister storeValueBeRobbed=new VirtualRegister(function.getVirRegister(),virtualRegister.type,AsmGenerate.pool.get(Register.s0),-stackTop,null);
//            storeValueBeRobbed.saveTheRegisterArgUse=true;
//            storeValueBeRobbed.needAdjustAddress=true;
//            stackTop+=size;
//            MachineInstruction storeV;
//            MachineInstruction loadV;
//            if(virtualRegister.type==0){
//                if(size==4) {
//                    storeV = new MachineInstruction(block, null, AsmOpcode.sw, physicRegisterUser, storeValueBeRobbed);
//                    loadV=new MachineInstruction(block,null,AsmOpcode.lw,physicRegisterUser,storeValueBeRobbed);
//                }
//                else {
//                    storeV = new MachineInstruction(block, null, AsmOpcode.sd, physicRegisterUser, storeValueBeRobbed);
//                    loadV=new MachineInstruction(block,null,AsmOpcode.ld,physicRegisterUser,storeValueBeRobbed);
//                    }
//                }
//            else{
//                storeV=new MachineInstruction(block,null,AsmOpcode.fsw,physicRegisterUser,storeValueBeRobbed);
//                loadV=new MachineInstruction(block,null,AsmOpcode.flw,physicRegisterUser,storeValueBeRobbed);
//            }
//            instruction.insertPreInstruction(storeV);
//            if(shouldInsertAfter ==null){
//                MachineInstruction inst=instruction.nextInstruction;
//                while(inst.getOpcode()!=AsmOpcode.call){
//                    inst=inst.nextInstruction;
//                }
//                if(inst.nextInstruction!=null&&inst.nextInstruction.isSaveCall){
//                    shouldInsertAfter=inst.nextInstruction;
//                }
//                else{
//                    shouldInsertAfter=inst;
//                }
//            }
//            shouldInsertAfter.insertNextInstruction(loadV);
//        }
//    }

    //根据操作数的类型来决定是否分配空间
    public void distribute(MachineBasicBlock block,MachineInstruction instruction){
        if(instruction.opcode==AsmOpcode.call){
            saveAllTempAndAReg(block,instruction);
            //将值置为空，以免影响下一条调用函数的指令
            shouldInsertAfter =null;
            if (instruction.nextInstruction!=null&&instruction.nextInstruction.isSaveCall){
                loadAllTempRegOrAndReg(block,instruction.nextInstruction);
            }
            else
                loadAllTempRegOrAndReg(block,instruction);
        }
        if(instruction.isPhiFirst()){
            VirtualRegister virtualRegister=(VirtualRegister) instruction.operand2.operand;
            if(!virtualRegister.phiHasJudge){
                virtualRegister.stackPosition=-stackTop;
                stackTop+=4;
                instruction.setPhiFirst(false);
                virtualRegister.phiHasJudge=true;
            }
        }
        else if(instruction.argUsingStack){
            VirtualRegister virtualRegister=(VirtualRegister) instruction.operand2.operand;
            if(stackTop%8!=0){
                stackTop=(stackTop/8+1)*8;
            }
            virtualRegister.stackPosition=-stackTop;
            stackTop+=8;
        }
//        //如果是将函数的结果存入目标寄存器的指令，我们需要判断数据来源是栈空间还是
//        if(instruction.isReturnNoPhi){
//
//        }
        //由于立即数只会出现在第二个操作数，因此第一个操作数如果非null，那么一定会是一个虚拟寄存器
        if(instruction.operand1!=null){
            Tool.modifyVirtualRegister(instruction.operand1.operand);
            //对于操作数
            //当不需要分配内存空间的时候，操作数大多是立即数，或者已经分配了物理寄存器，或是根据其他虚拟寄存器的的值来确定当前虚拟寄存器，此时其他虚拟寄存器一定过在当前虚拟寄存器使用前分配
            //能符合ifNeedRegisterOrStackSpace条件的操作数其实只有最基础的指令，比如说li，la的目标寄存器,操作数是其他指令的结果的时候，结果已经分配好空间了
            /*因为其他操作符合下面条件之一
                (1)大立即数已经用li或者li加fmv_s_x指令加载到了寄存器当中（如果指定的是栈空间，会先加载到寄存器再加载到对应栈空间）
                (2)小立即数直接再指令的第二个操作数的位置，直接使用
                (3)操作数是另外一条指令的结果，此时那条指令已经将结果存在了分配的指定位置，只需要注意如果指定的是栈空间，会先加载到寄存器再加载到对应栈空间
                操作数再当前结构中只可能是一条指令的结果或者一个立即数，因为全局标识符（除了全局单值常量）要使用都需要使用load指令加载，
                    局部标识符再当前编译器中只有局部数组需要分配空间，此时无论是取地址还是取值都需要用到gep指令，只是取值加了个load指令
                    局部单值标识符直接用立即数或者赋值表达式中=右值表表达式使用的指令表示
             */
            if(asm.Tool.ifNeedRegisterOrStackSpace(instruction.operand1.operand)){
                VirtualRegister register=(VirtualRegister) instruction.operand1.operand;
                getStackMemoryOrRegister(block,instruction,register,ValueNeedSpace.operand1);
            }
            //防止大立即数占用临时寄存器的形况，后续应该优化，因为当前无论大小立即数都设置了useT6=true
            else if(instruction.operand1.operand instanceof Imm){
                useTmp =true;
            }
            //已经分配需要检查是否更新了,此时需要替代并更行指令链的操作数还有原虚拟寄存器和新虚拟寄存器的使用者链,
            // 还需要检查当前虚拟寄存器是不是alloc的分配的栈空间的基址，是的话在第一次遇到需要调正他的偏移，
            //也需要检查当前虚拟寄存器是不是参数且分配在栈空间中，因为生成的时候是根据调用者的sp和fp生成的，而我们进入被调用者的时候，fp和sp都已经更新了，因此我们需要调整偏移
            else if(instruction.operand1.operand instanceof VirtualRegister virtualRegister&&!virtualRegister.isArg){
                //首先查看操作数的虚拟寄存器有没有修改（可能被抢夺了）
                virtualRegister=Tool.checkUpdateVirtualRegister(instruction,virtualRegister, ValueNeedSpace.operand1);
                //然后检查是否是栈空间，然后在当前指令前插入从栈空间取数据到寄存器的指令
                if(asm.Tool.useSpaceIsStackSpace(virtualRegister)){
                    if(virtualRegister.isAllocAddress&&virtualRegister.needAdjustAddress){
                        stackTop-=virtualRegister.allocSize;
                        virtualRegister.needAdjustAddress=false;
                        return;
                    }
                    useTmp=(!(instruction.operand2.operand instanceof VirtualRegister virtualRegister1)||(!virtualRegister1.useTmpRegister&&(virtualRegister1.physicRegister==null||virtualRegister1.physicRegister.id!=Register.t6)))&&!(instruction.operand2.operand instanceof PhysicRegister physicRegister&&physicRegister.id==Register.t6);
                    useRegisterAtAsm(block,instruction,virtualRegister,ValueNeedSpace.operand1, virtualRegister.type,Tool.getDataSize(virtualRegister), AsmOpcode.storeValueAfterInst(instruction.opcode),useTmp);
                }
            }
            else if(instruction.operand1.operand instanceof PhysicRegister physicRegister){
                if(physicRegister.id==Register.t6){
                    useTmp=true;
                }
            }
        }
        if(instruction.operand2!=null&&!instruction.isSaveCall){
            Tool.modifyVirtualRegister(instruction.operand2.operand);
            if(asm.Tool.ifNeedRegisterOrStackSpace(instruction.operand2.operand)){
                VirtualRegister register=(VirtualRegister) instruction.operand2.operand;
                getStackMemoryOrRegister(block,instruction,register,ValueNeedSpace.operand2);
            }
            else if(instruction.operand2.operand instanceof VirtualRegister virtualRegister&&!virtualRegister.isArg){
                virtualRegister=Tool.checkUpdateVirtualRegister(instruction,virtualRegister, ValueNeedSpace.operand2);
                if(asm.Tool.useSpaceIsStackSpace(virtualRegister)&&AsmOpcode.ifOperand2NeedStoreToRegister(instruction.opcode)){
                    useRegisterAtAsm(block,instruction,virtualRegister,ValueNeedSpace.operand2, virtualRegister.type,Tool.getDataSize(virtualRegister),false,!useTmp);
                }
                else if(virtualRegister.isAllocAddress&&virtualRegister.needAdjustAddress){
                    stackTop-=virtualRegister.allocSize;
                    virtualRegister.needAdjustAddress=false;
                    return;
                }
            }
        }
        if(instruction.res!=null){
            //有结果的指令中结果永远需要分配一块栈空间或者说一块真实的物理寄存器
            if(instruction.res.operand instanceof VirtualRegister register){
                getStackMemoryOrRegister(block,instruction,register,ValueNeedSpace.res);
            }
        }
    }

    //分配空间或者整数寄存器,position是虚拟寄存器对应的指令长的位置，参考ValueNeedSpace内部类
    public void getStackMemoryOrRegister(MachineBasicBlock block,MachineInstruction inst,VirtualRegister virtualRegister,int position){
        int registerType=virtualRegister.getType();
        //已有物理寄存器无需再分配,只需要检查是否是
        if(virtualRegister.getPhysicRegister()==null){
            //有使用专门用来操作栈空间的寄存器标签的话使用专用寄存器，但因为整数寄存器只设置了一个整数寄存器t6，因此需要判断是否有操作数使用了专用临时寄存器
            if(virtualRegister.useTmpRegister&&(registerType==0&&!useTmp||registerType==1)){
                if(registerType==0){
                    virtualRegister.physicRegister=AsmGenerate.pool.get(Register.t6);
                }
                else{
                    //根据是否有使用过专用临时寄存器
                    if(!useTmp)
                        virtualRegister.physicRegister=AsmGenerate.pool.get(Register.ft10);
                    else
                        virtualRegister.physicRegister=AsmGenerate.pool.get(Register.ft11);
                }
                useTmp=true;
            }
            else{
                //当空闲寄存器为0是，需要获取virtualRegister存储的抢夺寄存器优先系数，比较当前有着所有最小抢占寄存器优先系数的值值的系数查看是否可以抢占寄存器
                if(registerType==0&&freeIRegister.isEmpty()||registerType==1&&freeFRegister.isEmpty()){
                    //获取当前拥有寄存器的ssa值中抢夺寄存器优先系数最低的一个
                   getSmallestScoreValue(registerType);
                    int score=Tool.getOptimizationScore(virtualRegister);
                    if(registerType==0&&score>Tool.getOptimizationScore(smallestScoreIValue)
                            ||registerType==1&&score>Tool.getOptimizationScore(smallestScoreFValue)){
                        //将某个即将被抢夺的寄存器中的值存储到栈空间,register被抢夺的寄存器
                        PhysicRegister register=storeTheVBeRobbed(function,block,inst, virtualRegister, registerType);
                        virtualRegister.setPhysicRegister(register);
                        distribute.put(register.id,virtualRegister);
                    }
                    //因为li和la指令，第一个操作数都是一个具体寄存器，如果此时我们分配的是一块栈空间，那我们需要先用一个寄存器存值，然后再转到栈空间中
                    //如果是运算指令的结果的话，我们需要先用一个寄存器存运算结果，然后再转到栈空间
                    else{
                        //分配栈空间
                        virtualRegister.setPhysicRegister(fp);
                        int size=virtualRegister.value.getDataSize();
                        virtualRegister.stackPosition= makeSureAlign(size);
                        useRegisterAtAsm(block,inst,virtualRegister,position,registerType,size,true,false);
                    }
                }
                else{
                    //获取一个物理寄存器
                    virtualRegister.setPhysicRegister(getFreeRegister(virtualRegister));
                    if(virtualRegister.value!=null)
                        distribute.put(virtualRegister.physicRegister.id,virtualRegister);
                }
            }
        }
    }

    //保证分配的栈空间基址是按数据类型大小对齐的
    public int makeSureAlign(int size){
        int start;
        //确保分配的空间地址是对齐的
        if(stackTop %size!=0){
            start= -(stackTop +size- stackTop %size);
            stackTop =((stackTop +size)/size+1)*size;
        }
        else{
            start= -stackTop;
            stackTop +=size;
        }
        return start;
    }

    //获取一个正在空闲的寄存器
    public PhysicRegister getFreeRegister(VirtualRegister virtualRegister){
        if(virtualRegister.getType()==0)
            return getFreeIRegister();
        else
            return getFreeFRegister();
    }

    //获取一个正在空闲的整型寄存器,无论是整数寄存器还是浮点寄存器都是优先获取临时，其实是参数，最后是保护
    public PhysicRegister getFreeIRegister(){
        PhysicRegister register=getFreeTIRegister();
        if(register==null)
            register=getFreeAIRegister();
        if(register==null)
            register=getFreeSIRegister();
        return register;
    }

    //获取未使用的临时整数寄存器
    public PhysicRegister getFreeTIRegister(){
        PhysicRegister register=traverseFreeIRegister(Register.t0,Register.t2);
        if(register==null)
            register=traverseFreeIRegister(Register.t3,Register.t6);
        return register;
    }

    //获取未使用的保护寄存器
    public PhysicRegister getFreeSIRegister(){
        PhysicRegister register=traverseFreeIRegister(Register.s1,Register.s1);
        if(register==null)
            register=traverseFreeIRegister(Register.s2,Register.s11);
        if(register!=null)
            protectedRegisters.add(register.id);
        return register;
    }

    //获取未使用的参数寄存器
    public PhysicRegister getFreeAIRegister(){
        PhysicRegister register= traverseFreeIRegister(Register.a0,Register.a7);
        return register;
    }

    //遍历范围找出空闲寄存器
    public PhysicRegister traverseFreeIRegister(int index,int end){
        for(int i=index;i<=end;i++){
            if(freeIRegister.contains(i)){
                freeIRegister.remove(i);
                return AsmGenerate.pool.get(i);
            }
        }
        return null;
    }

    //获取一个正在空闲的浮点寄存器
    public PhysicRegister getFreeFRegister(){
        PhysicRegister register=getFreeTFRegister();
        if(register==null)
            register=getFreeAFRegister();
        if(register==null)
            register=getFreeSFRegister();
        return register;
    }

    //获取未使用的临时整数寄存器
    public PhysicRegister getFreeTFRegister(){
        PhysicRegister register=traverseFreeFRegister(Register.ft1,Register.ft7);
        if(register==null)
            register=traverseFreeFRegister(Register.ft8,Register.ft8);
        return register;
    }

    //获取未使用的保护寄存器
    public PhysicRegister getFreeSFRegister(){
        PhysicRegister register=traverseFreeFRegister(Register.fs0,Register.fs1);
        if(register==null)
            register=traverseFreeFRegister(Register.fs2,Register.fs11);
        if(register!=null)
            protectedRegisters.add(register.id);
        return register;
    }

    //获取未使用的参数寄存器
    public PhysicRegister getFreeAFRegister(){
        return traverseFreeFRegister(Register.fa0,Register.fa7);
    }

    //遍历范围找出空闲寄存器
    public PhysicRegister traverseFreeFRegister(int index,int end){
        for(int i=index;i<=end;i++){
            if(freeFRegister.contains(i)){
                freeFRegister.remove(i);
                return AsmGenerate.pool.get(i);
            }
        }
        return null;
    }

    //针对la和li指令，还有运算指令的结果的时候，由于我们指令操作的是寄存器，当分配到的空间是栈空间的时候，我们需要用一个临时寄存器来存放结果或者操作数，使用完再存放到栈空间,因此需要在指令后方插入从寄存器获取数据存到栈空间的值（la，li实际上是把第二个操作数的数据存放到第一个操作数中）
    //针对普通指令的操作数，由于我们指令操作的是寄存器或者立即数，因此当分配的空间是栈空间的时候，我们需要从栈空间中加载数据到一个临时寄存器，加载完才执行指令，因此需要在指令前方插入从栈空间中读取数据的指令
    public void useRegisterAtAsm(MachineBasicBlock block,MachineInstruction inst,VirtualRegister virtualRegister,int position,int registerType,int size,boolean isAfter,boolean useTemp){
        VirtualRegister temp;
        if(useTemp){
            //可直接使用专用的临时寄存器，因为指令操作完之后才将值覆盖
            if(registerType==0){
                temp=new VirtualRegister(function.getVirRegister(),registerType,AsmGenerate.pool.get(Register.t6),null);
            }
            else
                temp=new VirtualRegister(function.getVirRegister(),registerType,AsmGenerate.pool.get(Register.ft11),null);
        }
        else{
            if(registerType==0){
                if(!freeIRegister.isEmpty()){
                    PhysicRegister physicRegister=getFreeIRegister();
                    temp=new VirtualRegister(function.getVirRegister(),registerType,physicRegister,virtualRegister.value);
                    distribute.put(physicRegister.id,temp);
                }
                else{
                    getSmallestScoreValue(registerType);
                    PhysicRegister register=storeTheVBeRobbed(function,block,inst, virtualRegister, registerType);
                    virtualRegister.setPhysicRegister(register);
                    distribute.put(register.id,virtualRegister);
                    temp=new VirtualRegister(function.getVirRegister(),registerType,register,virtualRegister.value);
                }
            }
            else{
                if(!freeFRegister.isEmpty()){
                    PhysicRegister physicRegister=getFreeFRegister();
                    temp=new VirtualRegister(function.getVirRegister(),registerType,physicRegister,virtualRegister.value);
                    distribute.put(physicRegister.id,temp);
                }
                else{
                    getSmallestScoreValue(registerType);
                    PhysicRegister register=storeTheVBeRobbed(function,block,inst, virtualRegister, registerType);
                    virtualRegister.setPhysicRegister(register);
                    distribute.put(register.id,virtualRegister);
                    temp=new VirtualRegister(function.getVirRegister(),registerType,register,virtualRegister.value);
                }
            }
        }
        inst.changeData(temp,Tool.getUse(inst,position),position);
        if(isAfter)
            //将寄存器的值存储到栈空间当中，并存储指令插入到inst后方
            loadRegisterDataToStackSpace(block,temp,virtualRegister,inst,registerType,size);
        else
            //从栈空间中取值存到寄存器当中，并将指令插入到inst前方
            loadStackSpaceDataToRegister(block,temp,virtualRegister,inst,registerType,size);
    }

    //将栈空间的值存储到寄存器当中，并将存储指令插入到inst前方
    public void loadStackSpaceDataToRegister(MachineBasicBlock block,VirtualRegister temp,VirtualRegister dest,MachineInstruction inst,int registerType,int size){
        //在指令后面插入将寄存器的数据加载到分配的栈空间的指令
        MachineInstruction storeDataToStackSpace;
        if(registerType==0){
            if(size==4)
                storeDataToStackSpace=new MachineInstruction(block,null,AsmOpcode.lw,temp,dest);
            else
                storeDataToStackSpace=new MachineInstruction(block,null,AsmOpcode.ld,temp,dest);
        }
        else
            storeDataToStackSpace=new MachineInstruction(block,null,AsmOpcode.fsw,temp,dest);
        inst.insertPreInstruction(storeDataToStackSpace);
    }

    //将寄存器的值存储到栈空间当中，并将存储指令插入到inst后方
    public void loadRegisterDataToStackSpace(MachineBasicBlock block,VirtualRegister temp,VirtualRegister dest,MachineInstruction inst,int registerType,int size){
        //在指令后面插入将寄存器的数据加载到分配的栈空间的指令
        MachineInstruction storeDataToStackSpace;
        if(registerType==0){
            if(size==4)
                storeDataToStackSpace=new MachineInstruction(block,null,AsmOpcode.sw,temp,dest);
            else
                storeDataToStackSpace=new MachineInstruction(block,null,AsmOpcode.sd,temp,dest);
        }
        else
            storeDataToStackSpace=new MachineInstruction(block,null,AsmOpcode.fsw,temp,dest);
        inst.insertNextInstruction(storeDataToStackSpace);
    }

    //将某个即将被抢夺的寄存器中的值存储到栈空间,并更新被抢夺者值的存储空间,返回值是抢夺者将要放到的真实寄存器
    public PhysicRegister storeTheVBeRobbed(MachineFunction function,MachineBasicBlock block,MachineInstruction instruction,VirtualRegister snatcher,int registerType){
        //被抢寄存器的值
        Value valueBeRobbed;
        //获取等待被抢夺的真实寄存器
        PhysicRegister waitToRob;
        if(registerType==0){
            valueBeRobbed=smallestScoreIValue.value;
            waitToRob=smallestScoreIValue.physicRegister;
        }
        else{
            valueBeRobbed=smallestScoreFValue.value;
            waitToRob=smallestScoreFValue.physicRegister;
        }
        //寄存器值所需要的站控大小
        int size= valueBeRobbed.getDataSize();
        //将存储寄存器原来值的栈空间基址
        VirtualRegister storeValueBeRubbedSpace=new VirtualRegister(function.getVirRegister(),registerType,fp,makeSureAlign(size),valueBeRobbed);
        valueBeRobbed.setVirtualRegister(storeValueBeRubbedSpace);
        MachineInstruction storeValueBeRubbed;
        //抢夺寄存器前需要把寄存器原来存储的值存储到栈空间
        if(registerType==0){
            if(size==4)
                storeValueBeRubbed=new MachineInstruction(block,null,AsmOpcode.sw,waitToRob,storeValueBeRubbedSpace);
            else
                storeValueBeRubbed=new MachineInstruction(block,null,AsmOpcode.sd,waitToRob,storeValueBeRubbedSpace);
        }
        else{
            storeValueBeRubbed=new MachineInstruction(block,null,AsmOpcode.fsw,waitToRob,storeValueBeRubbedSpace);
        }
        //将指令插入到指令链
        instruction.insertPreInstruction(storeValueBeRubbed);
        return waitToRob;
    }

    //遍历列表，type为0时找出使用整数寄存器中value优先系数最低的值，否则找出浮点寄存器中value优先系数最低的值
    public void getSmallestScoreValue(int type){
        int minScore=Integer.MAX_VALUE;
        for(Map.Entry<Integer,VirtualRegister> entry:distribute.entrySet()){
            VirtualRegister register=entry.getValue();
            if(register.getType()==type){
                Value value=entry.getValue().value;
                if(minScore>value.getOptimizationScore()){
                    if(type==0)
                        smallestScoreIValue=register;
                    else
                        smallestScoreFValue=register;
                    minScore=value.getOptimizationScore();
                }
            }
        }
    }

    public static class ValueNeedSpace{
        public static final int res=0,//结果分配的寄存器
            operand1=1,//操作数1分配的寄存器
            operand2=2//操作数2分配的寄存器
            ;
    }
}






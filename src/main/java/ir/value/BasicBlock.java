package ir.value;

import asm.Label;
import asm.MachineBasicBlock;
import ir.IRBuilder;
import ir.SmallVector;
import ir.LLVMContext;
import ir.identity.ValueType;
import ir.type.PointerType;
import ir.value.function.Function;
import ir.value.instruction.Instruction;
import ir.value.instruction.PHINode;
import ir.value.use.Use;
import tool.Tool;

import java.util.*;

/*
    当他作为一个值，被作为一个User类时的终结指令Instruction所运用（作为他的操作数）时，此终结指令作为Instruction时的所属基本快BasicBlock就是当前块的前驱块
    关系大概是：
        当前BasicBlock处于使用他的终结指令Instruction的操作数列表中，
        终结指令Instruction作为当前BasicBlock的使用者存在BasicBlock的使用者列表中
*/
//基本块
public final class BasicBlock extends Value {
    private Function parent=null;
    //此块的第一条指令
    public Instruction head;
    //此块的最后一条指令
    public Instruction tail;
    /*
        preBlock和nextBlock是用来维护物理顺序的链表，而非控制流
        控制流顺序是由每个块的使用者列表和终结指令决定的，通过遍历操作数列表找到使用使用当前块的终结指令而得到控制流前驱块
            而终结指令的操作数就是会跳转到的控制流后继块
    */
    //此块的前一个基本块
    public BasicBlock preBlock;
    //此块的下一个物理块
    public BasicBlock nextBlock;
    //终结指令
    Instruction terminator=null;
    //当前基本块的ssa映射，左边是标识符的名字，右边是当前ssa版本值
    HashMap<String, Value> currentBlock=new HashMap<>();
    //本是否有过赋值，由于常量计算的时候会自动计算结果更改ssa的映射表而不生成计算指令，因此需要有一个标志
    public boolean hasAssign=false;
    Label label=null;
    MachineBasicBlock machineBasicBlock=null;
    //将phinode节点加入当前块的phinode链表
    private ArrayDeque<PHINode> phiNodes=new ArrayDeque<>();

    public BasicBlock(LLVMContext context, String name, Function parent, BasicBlock insertBefore) {
        super(context.getLabelType(), ValueType.BasicBlockVal);
        init(parent,insertBefore,name);
    }

    public BasicBlock(LLVMContext context, String name,Function parent) {
        super(context.getLabelType(), ValueType.BasicBlockVal);
        init(parent,null,name);
    }

    private void init(Function parent,BasicBlock insertBefore,String name) {
        if(parent!=null)
            insertInfo(parent,insertBefore);
        else
            if(insertBefore!=null)
                throw new IllegalArgumentException("当没有所属函数的时候，不能往基本快前插入基本块");
        setName(name);
    }

    //这个方法是用来改变链表顺序的，不改变def-use链（表示值与其使用者）
    void insertInfo(Function newParent,BasicBlock insertBefore){
        Objects.requireNonNull(newParent, "基本块需要属于一个函数");
         if(parent!=null)
             throw new IllegalArgumentException("当前基本快已经有所属函数了");
         parent=newParent;
         //加入到指定块前
         if(insertBefore!=null){
             parent.addBlockBefore(this,insertBefore);
         }
         //假如搭配函数基本块尾巴
         else {
             parent.addTail(this);
         }
    }

    //往当前基本块头部添加指令
    public void insertHead(Instruction instruction) {
        if(head == null) {
            tail = instruction;
            instruction.setParent(this);
            head=instruction;
        }
        else {
            head.insertBefore(instruction);
        }
    }

    /*
         getSinglePredecessor和getUniquePredecessor的区别：
             getSinglePredecessor的多个前驱块中，即使前驱块相同，也会返回null
             getUniquePredecessor只检查所有前驱块是否来源相同
    */

    //获取前驱基本块，如果是单个则返回，如果是多个或者没有返回null
    public BasicBlock getSinglePredecessor(){
        Use temp=getUsedHead();
        BasicBlock predecessor=null;
        while(temp!=null){
            if(temp.getParent() instanceof Instruction instruction){
                if(instruction.isTerminator()){
                    if(predecessor==null)
                        predecessor=instruction.getParent();
                    else
                        return null;
                }
            }
            temp=temp.nextUse;
        }
        return predecessor;
    }

    //获取前驱基本块，如果是单个则返回，如果是多个或者没有返回null
    public BasicBlock getUniquePredecessor(){
        Use temp=getUsedHead();
        BasicBlock predecessor=null;
        while(temp!=null){
            if(temp.getParent() instanceof Instruction instruction){
                if(instruction.isTerminator()){
                    BasicBlock block=instruction.getParent();
                    if(block!=predecessor){
                        if(predecessor==null){
                            predecessor=instruction.getParent();
                        }
                        else
                            return null;
                    }
                    else
                        continue;
                }
            }
            temp=temp.nextUse;
        }
        return predecessor;
    }

    //找到所有前驱的方法
    public SmallVector<BasicBlock> getAllPredecessors(){
        Use temp=getUsedHead();
        SmallVector<BasicBlock> predecessors=null;
        while(temp!=null){
            if(temp.getParent() instanceof Instruction instruction){
                if(instruction.isTerminator()){
                    if(predecessors==null)
                        predecessors= new SmallVector<>(2);
                    BasicBlock predecessor=instruction.getParent();
                    predecessors.add(predecessor);
                }
            }
            temp=temp.nextUse;
        }
        return predecessors;
    }

    //获取所有前驱，但是相同的前驱块只存一个,即只有一个逻辑前驱的时候返回BasicBlock对象
    public SmallVector<BasicBlock> getAllUniquePredecessors(){
        Use temp=getUsedHead();
        SmallVector<BasicBlock> predecessors=null;
        while(temp!=null){
            if(temp.getParent() instanceof Instruction instruction){
                if(instruction.isTerminator()){
                    if(predecessors==null)
                        predecessors= new SmallVector<>(2);
                    BasicBlock predecessor=instruction.getParent();
                    if(!predecessors.contains(predecessor))
                        predecessors.add(predecessor);
                }
            }
            temp=temp.nextUse;
        }
        return predecessors;
    }

    //将当前块删除，并更新它所处的链表，并按需要更新所需要的头尾节点；
    public void removeFromFunc(){
        if(preBlock!=null)
            preBlock.nextBlock=nextBlock;
        if(nextBlock!=null)
            nextBlock.preBlock=preBlock;
        parent.updateHeadOrTail(this);
    }

    //判断当前块的前驱是都只有n个前驱，需要注意前驱不能是相同的
    public boolean hasNPredecessors(int n){
        int predecessorCount=0;
        Use temp=getUsedHead();
        SmallVector<BasicBlock> predecessors=null;
        while(temp!=null){
            if(temp.getParent() instanceof Instruction instruction){
                if(instruction.isTerminator()){
                    if(predecessors==null)
                        predecessors= new SmallVector<>(2);
                    BasicBlock predecessor=instruction.getParent();
                    if(!predecessors.contains(predecessor)){
                        predecessors.add(predecessor);
                        predecessorCount++;
                    }
                }
            }
            temp=temp.nextUse;
        }
        return predecessorCount==n;
    }

    //判断当前块是否有至少n个前驱块，需注意前驱块不能是相同的
    public boolean hasNPredecessorsOrMore(int n){
        int predecessorCount=0;
        Use temp=getUsedHead();
        SmallVector<BasicBlock> predecessors=null;
        while(temp!=null){
            if(temp.getParent() instanceof Instruction instruction){
                if(instruction.isTerminator()){
                    if(predecessors==null)
                        predecessors= new SmallVector<>(2);
                    BasicBlock predecessor=instruction.getParent();
                    if(!predecessors.contains(predecessor))
                        predecessorCount++;
                    if(predecessorCount==n)
                        return true;
                }
            }
            temp=temp.nextUse;
        }
        return false;
    }

    //获取所有控制流后继
    public Value[] getSuccessors(){
        if(terminator==null)
            return null;
        return terminator.getOperandValuesList();
    }

    //获取唯一的控制流前驱，即使前驱块相同也不算唯一
    public BasicBlock getSingleSuccessor(){
        if(terminator==null)
            return null;
        if(getNumberUseOperate()>1)
            return null;
        return (BasicBlock) terminator.getOperand(0);
    }

    //获取独特的后继，多个后继块是同一基本块的情况也算
    public BasicBlock getUniqueSuccessor(){
        if(terminator==null)
            return null;
        BasicBlock block=(BasicBlock) terminator.getOperand(0);
        if(numberUseOperate>2)
            return block==terminator.getOperand(1)?block:null;
        else
            if(terminator.checkIfSameOperandVal(block,1))
                return block;
       return null;
    }

//    //优化写
//    public void replacePhiUsesWith(BasicBlock oldA,BasicBlock newB){
//        ?
//    }

    //在当前基本块的尾部插入新的截断
    public void insertTail(Instruction instruction) {
        //当前基本快没有指令
        if(head == null) {
            head = instruction;
            tail=instruction;
            instruction.setParent(this);
        }
        else {
            //当前基本快只有一条指令
            if(head==tail){
                tail=instruction;
                tail.setPreInstruction(head);
                head.setNextInstruction(tail);
                instruction.setParent(this);
            }
            else
                tail.insertAfter(instruction);
        }
    }

    //从基本块中移除当前节点
    public void removeInstruction(Instruction instruction) {
        if(instruction==null)
            return;
        if(instruction.getParent()==this)
            instruction.removeInstruction();
    }

    //根据块创建或者更新PhiNode指令,block相当于ssaVersion的ssa映射的来源块
    public void initSSAMapping(IRBuilder irBuilder,Function function,BasicBlock block, Map<String,Value> ssaVersion){
        //至少有3个前驱的时候代表已经成成过phiNode节点，此时修改对应的phiNode就行
        if(hasNPredecessorsOrMore(3)){
            addPhiNodeSource(block,ssaVersion);
        }
        //只有两个前驱代表要生成phiNode指令
        else if(hasNPredecessors(2)){
            //设置PhiNode指令的插入点是该块的第一条指令之前,如果为空，则直接插入块尾就行
            BasicBlock basicBlock=irBuilder.getBlock();
            Instruction instruction=basicBlock.getHead();
            if(instruction!=null)
                irBuilder.setInstruction(instruction);
            else
                irBuilder.setBlock(basicBlock);
            HashMap<String,Value> newSSAVersion=new HashMap<>();
            for(Map.Entry<String,Value> entry:currentBlock.entrySet()){
                String key=entry.getKey();
                Value value=entry.getValue();
                //小的局部数组放在ssa里面，不用变
                if(Tool.judgeIsArray(value)){
                    newSSAVersion.put(key,value);
                    continue;
                }
                PHINode phiNode=(PHINode) irBuilder.createPhiNode(value.type, function.getName(key));
                phiNode.addIncoming(ssaVersion.get(key),block);
                SmallVector<BasicBlock> vector=getAllPredecessors();
                if(vector.getElement(0)!=block){
                    phiNode.addIncoming(entry.getValue(),vector.getElement(0));
                }
                else{
                    phiNode.addIncoming(entry.getValue(),vector.getElement(1));
                }
                newSSAVersion.put(key,phiNode);
            }
            this.currentBlock=newSSAVersion;
        }
        //只有一个前驱直接设置值
        else{
            setCurrentBlock(ssaVersion);
        }
    }

    //给phiNode增加来源和对应的ssa值
    public void addPhiNodeSource(BasicBlock block,Map<String,Value> ssaVersion){
        for(Map.Entry<String,Value> entry:currentBlock.entrySet()){
            String key=entry.getKey();
            //小的局部数组放在ssa里面，不用变
            if(Tool.judgeIsArray(entry.getValue())){
                continue;
            }
            PHINode phiNode=(PHINode) entry.getValue();
            phiNode.addIncoming(ssaVersion.get(key),block);
        }
    }

    //用来初始化当前块的ssa映射
    public void initSSAMapping(Map<String,Value> map){
        this.currentBlock=new HashMap<>(map);
    }


    public void setParent(Function parent) {
        this.parent = parent;
    }

    public Instruction getTail() {
        return tail;
    }

    public void setTail(Instruction tail) {
        this.tail = tail;
    }

    public Instruction getHead() {
        return head;
    }

    public void setHead(Instruction head) {
        this.head = head;
    }

    public Function getParent() {
        return parent;
    }

    public void setTerminator(Instruction terminator) {
        this.terminator = terminator;
    }

    //获取终止指令
    public Instruction getTerminator() {
        return terminator;
    }

    public Map<String, Value> getCurrentBlock() {
        return currentBlock;
    }

    public void setCurrentBlock(Map<String, Value> currentBlock) {
        this.currentBlock = new HashMap<>(currentBlock);
    }

    public void addSSA(String name, Value value) {
        currentBlock.put(name,value);
    }

    public Value getSSA(String name) {
        return currentBlock.get(name);
    }

    public Label getLabel() {
        return label;
    }

    public void setLabel(Label label) {
        this.label = label;
    }

    public MachineBasicBlock getMachineBasicBlock() {
        return machineBasicBlock;
    }

    public void setMachineBasicBlock(MachineBasicBlock machineBasicBlock) {
        this.machineBasicBlock = machineBasicBlock;
    }

    //遍历块链，找出ssa在最后一个使用块前经过了多少个块
    public int traverseFindAllBlock(BasicBlock block){
        BasicBlock basicBlock=this;
        int num=1;
        while(basicBlock!=block){
            num++;
            if(basicBlock!=null)
                basicBlock=basicBlock.nextBlock;
            else
                break;
        }
        return num;
    }

    public void addPhiNode(PHINode phiNode){
        phiNodes.push(phiNode);
    }

    public void removePhiNode(PHINode phiNode){
        phiNodes.remove(phiNode);
    }

    public ArrayDeque<PHINode> getPhiNodes(){
        return phiNodes;
    }

    @Override
    public String printInform() {
        System.out.println("%"+name+":");
        Instruction waitToPrint=head;
        while(waitToPrint!=null){
            System.out.println("\t"+waitToPrint.printInform());
            waitToPrint=waitToPrint.getNextInstruction();
        }
        System.out.println();
        return null;
    }
}

package ir.value.use;

import ir.value.Value;

//一条指令对应的操作数
public class Use{
    //引用的value对象
    Value val;
    //当前use的使用指令
    User parent;
    //value的use列表中此use的上一个节点
    public Use preUse ;
    //value的use链表中此use的下一个阶段
    public Use nextUse;

    public Use(User parent) {
        this.parent = parent;
    }

    //设置use的value节点，如果由旧value，则除妖把value的使用者列表中是use删除
    public void set(Value v) {
        if(val!=null)
            removeFromList();
        val=v;
        if(v!=null)
            v.addUse(this);
    }

    void reset(){
        val=null;
        parent=null;
        preUse=null;
        nextUse=null;
    }


    public void removeFromList(){
        if(parent.getUsedHead()==this&&parent.getUsedTail()==this){
            parent.setUsedHead(null);
            parent.setUsedTail(null);
        }
        else if(parent.getUsedTail()==this){
            parent.setUsedTail(preUse);
        }
        else if(parent.getUsedHead()==this){
            parent.setUsedHead(nextUse);
        }
        if(preUse!=null)
            preUse.nextUse=nextUse;
        if(nextUse!=null)
            nextUse.preUse=preUse;
    }

    public void addToList(Use use){
        this.nextUse=use;
        if(use!=null)
            use.preUse=this;
        preUse=null;
    }

    public int getOperandIndex() {
        int res= parent.getOperandIndex(this);
        if(res==-1)
            throw new IllegalArgumentException("未在对应user找到当前操作数");
        return res;
    }

    public void setVal(Value val) {
        if(this.val!=null)
            throw new RuntimeException("仅支持在新建一个use对象的时候使用此setVal方法");
        this.val = val;
    }


    public Value getVal() {
        return val;
    }

    public User getParent() {
        return parent;
    }

    public void setParent(User parent) {
        this.parent = parent;
    }

    public Use getPreUse() {
        return preUse;
    }

    public Use getNextUse() {
        return nextUse;
    }

    public void setPreUse(Use preUse) {
        this.preUse = preUse;
    }

    public void setNextUse(Use nextUse) {
        this.nextUse = nextUse;
    }
}

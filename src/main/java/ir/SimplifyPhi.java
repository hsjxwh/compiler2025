package ir;

import ir.value.BasicBlock;
import ir.value.Value;
import ir.value.function.Function;
import ir.value.instruction.PHINode;

import java.util.ArrayDeque;
import java.util.ArrayList;

public final class SimplifyPhi {
    //简化phinode节点
    public static void simplify(BasicBlock block) {
        ArrayDeque<PHINode> phiNodes=block.getPhiNodes();
        ArrayDeque<PHINode> stillStay=new ArrayDeque<>();
        while (!phiNodes.isEmpty()){
            //全部来源的数据都是一个数据
            boolean isAllSame=true;
            //全部来源的数据中，除了她本身就只有一个独特的值
            boolean onlyDifferent=true;
            PHINode phiNode=phiNodes.pop();
            //phinode的第一个来源值
            Value firstV=phiNode.getOperand(1);
            //第一个来源之等于phinode为null，不然就是第一个来源值
            Value unique=firstV==phiNode?null:firstV;
            for(int i=1,len=phiNode.sourceNum();i<len;i++){
                Value sourceValue=phiNode.getOperand(2*i+1);
                //如果不是全部都相等就设置成假
                if(isAllSame&&firstV!=sourceValue){
                    isAllSame=false;
                }
                if(onlyDifferent&&sourceValue!=phiNode){
                    if(unique==null)
                        unique=sourceValue;
                    else
                        onlyDifferent=false;
                }
                if(!onlyDifferent&&!isAllSame){
                    stillStay.push(phiNode);
                    break;
                }
                //所有值相等则替换
                if(i==len-1){
                    if(isAllSame){
                        phiNode.replaceAllPhiUsesWith(firstV);
                        phiNode.removeInstruction();
                    }
                    else if(onlyDifferent){
                        phiNode.numberUseOperate=0;
                        phiNode.replaceAllPhiUsesWith(unique);
                        phiNode.removeInstruction();
                    }
                }
            }
        }
        while(!stillStay.isEmpty()){
            phiNodes.push(stillStay.pop());
        }
    }
    public static void simplify(Module module){
        ArrayList<Function> functions=module.getFunctionsOrder();
        for(Function function:functions){
            BasicBlock basicBlock=function.getHead();
            while(basicBlock!=null){
                simplify(basicBlock);
                basicBlock=basicBlock.nextBlock;
            }
        }
    }
}

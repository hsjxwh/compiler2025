.section .text
.global get_one
get_one:
.Lentry_get_one:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
	j .LendBlock_get_one
.LendBlock_get_one:
	li a0,1
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 
.global deepWhileBr
deepWhileBr:
.Lentry_deepWhileBr:
	addi sp,sp,-64
	sd ra,56(sp)
	sd s0,48(sp)
	addi s0,sp,48
	addw t0,a1,a0
	sw t0,-32(s0)
	j .L1_deepWhileBr
.L1_deepWhileBr:
	li t1,75
	lw t6,-32(s0)
	slt t2,t6,t1
	bnez t2,.L2_deepWhileBr
	j .L3_deepWhileBr
.L2_deepWhileBr:
	li t3,100
	lw t6,-32(s0)
	slt t4,t6,t3
	lw t6,-32(s0)
	sw t6,-36(s0)
	bnez t4,.L5_deepWhileBr
	j .L6_deepWhileBr
.L5_deepWhileBr:
	lw t6,-32(s0)
	addiw t5,t6,42
	li a2,99
	sgt a3,t5,a2
	sw t5,-40(s0)
	bnez a3,.L8_deepWhileBr
	j .L9_deepWhileBr
.L8_deepWhileBr:
	li t6,0
	mv a0,t6
	call get_one
	mv a4,a0
	li a0,1
	xor a5,a4,a0
	sw t5,-44(s0)
	beqz a5,.L11_deepWhileBr
	j .L12_deepWhileBr
.L11_deepWhileBr:
	li a6,168
	sw a6,-44(s0)
	j .L12_deepWhileBr
.L12_deepWhileBr:
	lw t6,-44(s0)
	sw t6,-40(s0)
	j .L9_deepWhileBr
.L9_deepWhileBr:
	lw t6,-40(s0)
	sw t6,-36(s0)
	j .L6_deepWhileBr
.L6_deepWhileBr:
	lw t6,-36(s0)
	sw t6,-32(s0)
	j .L1_deepWhileBr
.L3_deepWhileBr:
	j .L0_deepWhileBr
.L0_deepWhileBr:
	j .LendBlock_deepWhileBr
.LendBlock_deepWhileBr:
	lw t6,-32(s0)
	mv a0,t6
	ld s0,48(sp)
	ld ra,56(sp)
	addi sp,sp,64
	ret 
.global main
main:
.Lentry_main:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
	li t6,2
	mv a0,t6
	li t6,2
	mv a1,t6
	call deepWhileBr
	mv t0,a0
	mv a0,t0
	call putint
	j .LendBlock_main
.LendBlock_main:
	li a0,0
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 

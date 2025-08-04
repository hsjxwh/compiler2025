.section .text
.global FourWhile
FourWhile:
.Lentry_FourWhile:
	addi sp,sp,-144
	sd ra,136(sp)
	sd s0,128(sp)
	sd s1,64(sp)
	sd s8,72(sp)
	sd s7,80(sp)
	sd s6,88(sp)
	sd s5,96(sp)
	sd s4,104(sp)
	sd s3,112(sp)
	sd s2,120(sp)
	addi s0,sp,128
	li t0,5
	li t1,6
	li t2,7
	li t3,10
	sw t3,-96(s0)
	sw t2,-100(s0)
	sw t1,-104(s0)
	sw t0,-108(s0)
.L1_FourWhile:
	li t4,20
	lw t6,-108(s0)
	slt t5,t6,t4
	bnez t5,.L2_FourWhile
	j .L3_FourWhile
.L2_FourWhile:
	lw t6,-108(s0)
	addiw a0,t6,3
	lw t6,-104(s0)
	sw t6,-112(s0)
	lw t6,-100(s0)
	sw t6,-116(s0)
	lw t6,-96(s0)
	sw t6,-120(s0)
.L5_FourWhile:
	li a1,10
	lw t6,-112(s0)
	slt a2,t6,a1
	bnez a2,.L6_FourWhile
	j .L7_FourWhile
.L6_FourWhile:
	lw t6,-112(s0)
	addiw a3,t6,1
	lw t6,-116(s0)
	sw t6,-124(s0)
	lw t6,-120(s0)
	sw t6,-128(s0)
.L9_FourWhile:
	li a4,7
	lw t6,-124(s0)
	xor a5,t6,a4
	beqz a5,.L10_FourWhile
	j .L11_FourWhile
.L10_FourWhile:
	lw t6,-124(s0)
	addiw a6,t6,-1
	lw t6,-128(s0)
	sw t6,-132(s0)
.L13_FourWhile:
	li a7,20
	lw t6,-132(s0)
	slt s1,t6,a7
	bnez s1,.L14_FourWhile
	j .L15_FourWhile
.L14_FourWhile:
	lw t6,-132(s0)
	addiw s2,t6,3
	sw s2,-132(s0)
	j .L13_FourWhile
.L15_FourWhile:
.L12_FourWhile:
	lw t6,-132(s0)
	addiw s3,t6,-1
	sw a6,-124(s0)
	sw s3,-128(s0)
	j .L9_FourWhile
.L11_FourWhile:
.L8_FourWhile:
	lw t6,-124(s0)
	addiw s4,t6,1
	sw a3,-112(s0)
	sw s4,-116(s0)
	lw t6,-128(s0)
	sw t6,-120(s0)
	j .L5_FourWhile
.L7_FourWhile:
.L4_FourWhile:
	lw t6,-112(s0)
	addiw s5,t6,-2
	sw a0,-108(s0)
	sw s5,-104(s0)
	lw t6,-116(s0)
	sw t6,-100(s0)
	lw t6,-120(s0)
	sw t6,-96(s0)
	j .L1_FourWhile
.L3_FourWhile:
.L0_FourWhile:
	lw t6,-104(s0)
	lw t6,-96(s0)
	addw s6,t6,t6
	lw t6,-108(s0)
	addw s7,t6,s6
	lw t6,-100(s0)
	addw s8,s7,t6
.LendBlock_FourWhile:
	mv a0,s8
	ld s2,120(sp)
	ld s3,112(sp)
	ld s4,104(sp)
	ld s5,96(sp)
	ld s6,88(sp)
	ld s7,80(sp)
	ld s8,72(sp)
	ld s1,64(sp)
	ld s0,128(sp)
	ld ra,136(sp)
	addi sp,sp,144
	ret 
.global main
main:
.Lentry_main:
	addi sp,sp,-48
	sd ra,40(sp)
	sd s0,32(sp)
	addi s0,sp,32
	call FourWhile
	mv t0,a0
.LendBlock_main:
	mv a0,t0
	ld s0,32(sp)
	ld ra,40(sp)
	addi sp,sp,48
	ret 

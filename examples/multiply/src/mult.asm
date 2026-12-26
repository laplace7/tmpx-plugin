init_mult_table
        .block
        sed                            ; binary decimal mode
        ldx #0
        stx summand

next_row
        lda #0
        ldy #10
store
        sta mult_table_hi, x
        clc
        adc summand
        inx
        dey
        bne store

        lda summand
        clc
        adc #1
        sta summand
        cpx #100
        bne next_row

        ldx #99
extract_digits
        lda mult_table_hi, x
        and #$0f
        sta mult_table_low, x
        lda mult_table_hi, x
        lsr a
        lsr a
        lsr a
        lsr a
        sta mult_table_hi, x
        dex
        bpl extract_digits
        cld
        rts
summand .byte 0
        .bend

print_mult_table
        .block
        ldy #0
loop
        lda (zp0lo), y
        jsr print_hex8
        iny
        cpy #100
        bne loop
        rts
        .bend

multiply
        .block
i1 .var zp0lo
i2 .var zp1lo
r .var zp2lo

i1_i .var zp3lo
i2_i .var zp3hi
r_i .var zp4lo

clear_result

        ldy #0
        beq end_i1_length
i1_length
        iny
end_i1_length
        lda (i1), y
        bpl i1_length
        sty r_i                        ; r_i = length(i1)

        ldy #0
        beq end_i2_length
i2_length
        iny
end_i2_length
        lda (i2), y
        bpl i2_length

        tya                            ; y = length(i2)
        clc
        adc r_i
        tay                            ; y = length(i1) + length(i2)

        lda #0
zero_r
        sta (r), y
        dey
        bpl zero_r

; breakpoint
        lda #0
        sta i1_i
        beq end_i1

mult_row
        sty r_i
        sta factor

        ldy #0
        sty i2_i
        sty overflow
        beq end_i2

next_digit
        ; product = factor * i2[y]
        clc
        ; lda (i2), y
        ldx factor
        adc mult_offset, x
        sta product_index
        tax
        lda mult_table_low, x

        ldy r_i
        ; clear carry not necessary
        ; last addition cannot produce an overflow
        sed
        adc (r), y
        adc overflow
        cld
        tax
        and #$0f
        sta (r), y                     ; r[y] = (r[y] + product + overflow) & $0f

        txa
        ; overflow
        lsr a
        lsr a
        lsr a
        lsr a
        ldx product_index
        clc
        adc mult_table_hi, x
        sta overflow

        inc r_i
        inc i2_i
        ldy i2_i
end_i2
        lda (i2), y
        bpl next_digit

        ldy r_i
        clc
        lda overflow
        adc (r), y
        sta (r), y

        inc i1_i
end_i1
        ldy i1_i
        lda (i1), y                    ; a := i1[y]
        bpl mult_row

        lda #$ff
        ldy r_i
        iny
        sta (r), y
        rts

product_index .byte 0
factor  .byte 0
overflow .byte 0
        .bend

n1      .repeat 20, 0
n2      .repeat 20, 0
result  .repeat 40, 0

mult_offset .byte 0, 10, 20, 30, 40, 50, 60, 70, 80, 90
mult_table_low .repeat 100, 0
mult_table_hi .repeat 100, 0

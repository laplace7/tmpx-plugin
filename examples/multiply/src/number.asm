read_number
        .block
ptr .var zp0lo

start .var zp1lo
end .var zp1hi

        ldy #0
        beq wait_key_press
next_char
        sec
        sbc #"0"
        sta (ptr), y
        iny
wait_key_press
        sty zp1lo
        jsr GETIN
        beq wait_key_press
        ldy zp1lo
        jsr putchar
        cmp #$0d
        bne next_char

        lda #$ff
        sta (ptr), y

        dey
        beq done
        
        sty end
        ldy #0
        sty start
        beq end_reverse
        
reverse lda (ptr), y ; end
        tax

        ldy start
        lda (ptr), y ; start
        ldy end
        sta (ptr), y

        ldy start
        txa
        sta (ptr), y

        inc start
        dec end
end_reverse
        ldy end
        cpy start 
        bcs reverse ; while end >= start
done
        rts
        .bend

print_number2
        .block
ptr .var zp0lo

        ldy #0
        beq end_loop
printx   iny
        clc
        adc #"0"
        jsr putchar
end_loop
        lda (ptr), y
        bpl printx
        rts
        .bend

print_number
        .block
ptr .var zp0lo

        ldy #0
        beq end_length
compute_length
        iny
end_length
        lda (ptr), y
        bpl compute_length

        dey
print_digit
        lda (ptr), y
        clc
        adc #"0"
        jsr putchar
        dey
        bpl print_digit
        rts
        .bend

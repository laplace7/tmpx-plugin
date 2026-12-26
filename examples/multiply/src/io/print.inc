; a:  value
print_hex8
        .block
        sta hexa
        stx hexx

        lda #"$"
        jsr putchar

        lda hexa

        jsr print_hex4

        lda #" "
        jsr putchar

        lda hexa
        ldx hexx
        rts
        .bend

print_hex16 ; a/x hi/lo
        .block
        sta hexa
        stx hexx
        sty hexy

        lda #"$"
        jsr putcpos

        lda hexa
        jsr print_hex4

        lda hexx
        jsr print_hex4

        lda #" "
        jsr putchar

        lda hexa
        ldx hexx
        ldy hexy
        rts
        .bend

print_hex4
        .block
        pha
        lsr a
        lsr a
        lsr a
        lsr a
        tax
        lda hex,x
        jsr putchar

        pla
        and #$0f
        tax
        lda hex,x
        jsr putchar
        rts
        .bend

hexa     .byte 0
hexx     .byte 0
hexy     .byte 0

putcpos  .byte 0

hex      .text "0123456789abcdef"

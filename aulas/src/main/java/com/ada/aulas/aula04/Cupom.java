package com.ada.aulas.aula04;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "cupons")
public class Cupom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String codigo;

    @Column(nullable = false)
    private double percentualDesconto;

    @Column(nullable = false)
    private double valorMinimoCompra;

    @Column(nullable = false)
    private double descontoMaximo;

    @Column(nullable = false)
    private LocalDate dataValidade;

    @Column(nullable = false)
    private boolean ativo;

    public Cupom() {
    }

    public Cupom(
            Long id,
            String codigo,
            double percentualDesconto,
            double valorMinimoCompra,
            double descontoMaximo,
            LocalDate dataValidade,
            boolean ativo
    ) {
        this.id = id;
        this.codigo = codigo;
        this.percentualDesconto = percentualDesconto;
        this.valorMinimoCompra = valorMinimoCompra;
        this.descontoMaximo = descontoMaximo;
        this.dataValidade = dataValidade;
        this.ativo = ativo;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public double getPercentualDesconto() {
        return percentualDesconto;
    }

    public void setPercentualDesconto(double percentualDesconto) {
        this.percentualDesconto = percentualDesconto;
    }

    public double getValorMinimoCompra() {
        return valorMinimoCompra;
    }

    public void setValorMinimoCompra(double valorMinimoCompra) {
        this.valorMinimoCompra = valorMinimoCompra;
    }

    public double getDescontoMaximo() {
        return descontoMaximo;
    }

    public void setDescontoMaximo(double descontoMaximo) {
        this.descontoMaximo = descontoMaximo;
    }

    public LocalDate getDataValidade() {
        return dataValidade;
    }

    public void setDataValidade(LocalDate dataValidade) {
        this.dataValidade = dataValidade;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }
}

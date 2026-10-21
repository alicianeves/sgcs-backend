package br.com.centrosocial.sgcs.Exception;

public class ProdutoDuplicadoException extends RuntimeException {
    private final Long produtoExistenteId;

    public ProdutoDuplicadoException(String message, Long produtoExistenteId) {
        super(message);
        this.produtoExistenteId = produtoExistenteId;
    }

    public Long getProdutoExistenteId() {
        return produtoExistenteId;
    }
}

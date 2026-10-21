package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.Brecho.ProdutoBrechoRequest;
import br.com.centrosocial.sgcs.DTO.Brecho.ProdutoBrechoResponse;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.Brecho.CategoriaProdutoBrecho;
import br.com.centrosocial.sgcs.Models.Brecho.ProdutoBrecho;
import br.com.centrosocial.sgcs.Repository.ProdutoBrechoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProdutoBrechoService {
    private final ProdutoBrechoRepository produtoBrechoRepository;

    public ProdutoBrechoService(ProdutoBrechoRepository produtoBrechoRepository) {
        this.produtoBrechoRepository = produtoBrechoRepository;
    }

    @Transactional(readOnly = true)
    public List<ProdutoBrechoResponse> listar(String busca, CategoriaProdutoBrecho categoria,
                                              Boolean status, Boolean disponivel) {
        return produtoBrechoRepository.buscar(normalizarOpcional(busca), categoria, status, disponivel).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProdutoBrechoResponse buscarPorId(Long id) {
        return toResponse(buscar(id));
    }

    @Transactional
    public ProdutoBrechoResponse cadastrar(ProdutoBrechoRequest request) {
        ProdutoBrecho produto = new ProdutoBrecho();
        aplicar(produto, request);
        produto.setStatus(true);
        produto.setDataCriacao(LocalDateTime.now());
        produto.setDataInativacao(null);
        return toResponse(produtoBrechoRepository.save(produto));
    }

    @Transactional
    public ProdutoBrechoResponse atualizar(Long id, ProdutoBrechoRequest request) {
        ProdutoBrecho produto = buscar(id);
        aplicar(produto, request);
        return toResponse(produtoBrechoRepository.save(produto));
    }

    @Transactional
    public void inativar(Long id) {
        ProdutoBrecho produto = buscar(id);
        if (!produto.isStatus()) return;
        produto.setStatus(false);
        produto.setDataInativacao(LocalDateTime.now());
        produtoBrechoRepository.save(produto);
    }

    @Transactional
    public void reativar(Long id) {
        ProdutoBrecho produto = buscar(id);
        if (produto.isStatus()) return;
        produto.setStatus(true);
        produto.setDataInativacao(null);
        produtoBrechoRepository.save(produto);
    }

    private ProdutoBrecho buscar(Long id) {
        return produtoBrechoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto do Brechó não encontrado."));
    }

    private void aplicar(ProdutoBrecho produto, ProdutoBrechoRequest request) {
        produto.setNome(normalizarTexto(request.nome()));
        produto.setCategoria(request.categoria());
        produto.setQuantidadeRecebida(request.quantidadeRecebida().intValueExact());
        produto.setTamanho(normalizarOpcional(request.tamanho()));
        produto.setEstadoConservacao(request.estadoConservacao());
        produto.setDescricao(normalizarOpcional(request.descricao()));
        produto.setValorSugerido(request.valorSugerido());
    }

    private String normalizarTexto(String valor) {
        return valor.trim().replaceAll("\\s+", " ");
    }

    private String normalizarOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : normalizarTexto(valor);
    }

    private ProdutoBrechoResponse toResponse(ProdutoBrecho produto) {
        int quantidadeDisponivel = produto.getQuantidadeRecebida();
        return new ProdutoBrechoResponse(
                produto.getId(), produto.getNome(), produto.getCategoria(), produto.getQuantidadeRecebida(),
                quantidadeDisponivel, quantidadeDisponivel > 0, produto.getTamanho(),
                produto.getEstadoConservacao(), produto.getDescricao(), produto.getValorSugerido(),
                produto.isStatus(), produto.getDataCriacao(), produto.getDataInativacao());
    }
}

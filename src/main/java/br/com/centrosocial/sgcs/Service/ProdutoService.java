package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.CestaBasica.ProdutoRequest;
import br.com.centrosocial.sgcs.DTO.CestaBasica.ProdutoResponse;
import br.com.centrosocial.sgcs.Exception.ConflictException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.CestaBasica.Produto;
import br.com.centrosocial.sgcs.Repository.ProdutoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProdutoService {
    private final ProdutoRepository produtoRepository;

    public ProdutoService(ProdutoRepository produtoRepository) {
        this.produtoRepository = produtoRepository;
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listar(String busca, Boolean status) {
        return produtoRepository.buscar(normalizar(busca), status).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscarPorId(Long id) {
        return toResponse(buscar(id));
    }

    @Transactional
    public ProdutoResponse cadastrar(ProdutoRequest request) {
        String nome = request.nome().trim();
        validarNomeUnico(nome, null);

        Produto produto = new Produto();
        produto.setNome(nome);
        produto.setDescricao(normalizar(request.descricao()));
        produto.setStatus(true);
        produto.setDataCriacao(LocalDateTime.now());
        produto.setDataInativacao(null);
        return toResponse(produtoRepository.save(produto));
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoRequest request) {
        Produto produto = buscar(id);
        String nome = request.nome().trim();
        validarNomeUnico(nome, id);

        produto.setNome(nome);
        produto.setDescricao(normalizar(request.descricao()));
        return toResponse(produtoRepository.save(produto));
    }

    @Transactional
    public void inativar(Long id) {
        Produto produto = buscar(id);
        if (!produto.isStatus()) return;
        produto.setStatus(false);
        produto.setDataInativacao(LocalDateTime.now());
        produtoRepository.save(produto);
    }

    @Transactional
    public void reativar(Long id) {
        Produto produto = buscar(id);
        if (produto.isStatus()) return;
        produto.setStatus(true);
        produto.setDataInativacao(null);
        produtoRepository.save(produto);
    }

    private Produto buscar(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
    }

    private void validarNomeUnico(String nome, Long id) {
        boolean existente = id == null
                ? produtoRepository.existsByNomeIgnoreCase(nome)
                : produtoRepository.existsByNomeIgnoreCaseAndIdNot(nome, id);
        if (existente) throw new ConflictException("Nome de produto já cadastrado.");
    }

    private String normalizar(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private ProdutoResponse toResponse(Produto produto) {
        return new ProdutoResponse(
                produto.getId(), produto.getNome(), produto.getDescricao(), produto.isStatus(),
                produto.getDataCriacao(), produto.getDataInativacao());
    }
}

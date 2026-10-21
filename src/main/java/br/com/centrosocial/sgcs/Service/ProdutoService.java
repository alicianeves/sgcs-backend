package br.com.centrosocial.sgcs.Service;

import br.com.centrosocial.sgcs.DTO.CestaBasica.ProdutoRequest;
import br.com.centrosocial.sgcs.DTO.CestaBasica.ProdutoResponse;
import br.com.centrosocial.sgcs.Exception.ProdutoDuplicadoException;
import br.com.centrosocial.sgcs.Exception.ResourceNotFoundException;
import br.com.centrosocial.sgcs.Models.CestaBasica.CategoriaProduto;
import br.com.centrosocial.sgcs.Models.CestaBasica.Produto;
import br.com.centrosocial.sgcs.Models.CestaBasica.TipoEmbalagem;
import br.com.centrosocial.sgcs.Models.CestaBasica.UnidadeMedida;
import br.com.centrosocial.sgcs.Repository.ProdutoRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class ProdutoService {
    private final ProdutoRepository produtoRepository;
    private final ProdutoDuplicidadeResolver produtoDuplicidadeResolver;

    public ProdutoService(ProdutoRepository produtoRepository,
                          ProdutoDuplicidadeResolver produtoDuplicidadeResolver) {
        this.produtoRepository = produtoRepository;
        this.produtoDuplicidadeResolver = produtoDuplicidadeResolver;
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listar(String busca, CategoriaProduto categoria, Boolean status) {
        return produtoRepository.buscar(normalizarOpcional(busca), categoria, status).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscarPorId(Long id) {
        return toResponse(buscar(id));
    }

    @Transactional
    public ProdutoResponse cadastrar(ProdutoRequest request) {
        DadosProduto dados = validarENormalizar(request);
        validarApresentacaoUnica(dados.chaveIdentificacao(), null);

        Produto produto = new Produto();
        aplicar(produto, dados);
        produto.setStatus(true);
        produto.setDataCriacao(LocalDateTime.now());
        produto.setDataInativacao(null);
        return salvar(produto, dados.chaveIdentificacao());
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoRequest request) {
        Produto produto = buscar(id);
        DadosProduto dados = validarENormalizar(request);
        validarApresentacaoUnica(dados.chaveIdentificacao(), id);
        aplicar(produto, dados);
        return salvar(produto, dados.chaveIdentificacao());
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

    private DadosProduto validarENormalizar(ProdutoRequest request) {
        String nome = normalizarTexto(request.nome());
        String descricao = normalizarOpcional(request.descricao());
        String embalagemOutra = normalizarOpcional(request.embalagemOutra());

        if (request.tipoEmbalagem() == TipoEmbalagem.OUTRA) {
            if (embalagemOutra == null) {
                throw new IllegalArgumentException("Informe a embalagem quando o tipo selecionado for Outra.");
            }
        } else {
            embalagemOutra = null;
        }

        boolean possuiQuantidade = request.quantidade() != null;
        boolean possuiUnidade = request.unidadeMedida() != null;
        if (possuiQuantidade != possuiUnidade) {
            throw new IllegalArgumentException("Quantidade e unidade de medida devem ser informadas em conjunto.");
        }
        if (possuiQuantidade && request.unidadeMedida() == UnidadeMedida.UNIDADE
                && request.quantidade().stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("A quantidade em unidades deve ser um número inteiro.");
        }

        BigDecimal quantidade = possuiQuantidade ? request.quantidade().stripTrailingZeros() : null;
        String chave = criarChave(nome, request.tipoEmbalagem(), embalagemOutra, quantidade, request.unidadeMedida());
        return new DadosProduto(nome, request.categoria(), request.tipoEmbalagem(), embalagemOutra,
                quantidade, request.unidadeMedida(), descricao, chave);
    }

    private String criarChave(String nome, TipoEmbalagem embalagem, String embalagemOutra,
                              BigDecimal quantidade, UnidadeMedida unidade) {
        String quantidadeCanonica = "SEM_QUANTIDADE";
        String unidadeCanonica = "SEM_UNIDADE";
        if (quantidade != null) {
            BigDecimal valorBase = quantidade;
            unidadeCanonica = unidade.name();
            if (unidade == UnidadeMedida.KG) {
                valorBase = quantidade.multiply(BigDecimal.valueOf(1000));
                unidadeCanonica = UnidadeMedida.G.name();
            } else if (unidade == UnidadeMedida.L) {
                valorBase = quantidade.multiply(BigDecimal.valueOf(1000));
                unidadeCanonica = UnidadeMedida.ML.name();
            }
            quantidadeCanonica = valorBase.stripTrailingZeros().toPlainString();
        }
        return String.join("|", normalizarParaChave(nome), embalagem.name(),
                embalagemOutra == null ? "" : normalizarParaChave(embalagemOutra),
                quantidadeCanonica, unidadeCanonica);
    }

    private void validarApresentacaoUnica(String chave, Long idAtual) {
        produtoRepository.findByChaveIdentificacao(chave)
                .filter(produto -> !produto.getId().equals(idAtual))
                .ifPresent(this::lancarDuplicidade);
    }

    private ProdutoResponse salvar(Produto produto, String chave) {
        try {
            return toResponse(produtoRepository.saveAndFlush(produto));
        } catch (DataIntegrityViolationException exception) {
            Long existenteId = produtoDuplicidadeResolver.buscarId(chave);
            if (existenteId != null) {
                throw new ProdutoDuplicadoException(
                        "Este produto já está cadastrado com a mesma apresentação.", existenteId);
            }
            throw exception;
        }
    }

    private void lancarDuplicidade(Produto existente) {
        throw new ProdutoDuplicadoException(
                "Este produto já está cadastrado com a mesma apresentação.", existente.getId());
    }

    private void aplicar(Produto produto, DadosProduto dados) {
        produto.setNome(dados.nome());
        produto.setCategoria(dados.categoria());
        produto.setTipoEmbalagem(dados.tipoEmbalagem());
        produto.setEmbalagemOutra(dados.embalagemOutra());
        produto.setQuantidade(dados.quantidade());
        produto.setUnidadeMedida(dados.unidadeMedida());
        produto.setDescricao(dados.descricao());
        produto.setChaveIdentificacao(dados.chaveIdentificacao());
    }

    private Produto buscar(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
    }

    private String normalizarTexto(String valor) {
        return valor.trim().replaceAll("\\s+", " ");
    }

    private String normalizarOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : normalizarTexto(valor);
    }

    private String normalizarParaChave(String valor) {
        return normalizarTexto(valor).toLowerCase(Locale.ROOT);
    }

    private ProdutoResponse toResponse(Produto produto) {
        return new ProdutoResponse(
                produto.getId(), produto.getNome(), produto.getCategoria(), produto.getTipoEmbalagem(),
                produto.getEmbalagemOutra(), produto.getQuantidade(), produto.getUnidadeMedida(),
                produto.getDescricao(), produto.isStatus(), produto.getDataCriacao(), produto.getDataInativacao());
    }

    private record DadosProduto(
            String nome,
            CategoriaProduto categoria,
            TipoEmbalagem tipoEmbalagem,
            String embalagemOutra,
            BigDecimal quantidade,
            UnidadeMedida unidadeMedida,
            String descricao,
            String chaveIdentificacao
    ) {
    }
}

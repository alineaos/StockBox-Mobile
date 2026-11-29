package com.example.stockbox

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview as CameraXPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

private val CorAzul = Color(0xFF0D2240)
private val CorVerde = Color(0xFF3EC9A7)
private val CorVerdeStatus = Color(0xFF1E8E5A)
private val CorVermelhoStatus = Color(0xFFD93025)
private val CorCinzaTexto = Color(0xFF475166)
private val CorFundoCard = Color(0xFFF5F7FA)
private const val ESTOQUE_MINIMO_PADRAO = 20.0

data class ProdutoItem(
    val codigoBarra: String,
    val nome: String,
    val quantidade: Double,
    val estoqueMinimo: Double,
    val ultimoPrecoCusto: Double
)

@Composable
fun ScannerAoVivoCamera(
    onCodigoDetectado: (String) -> Unit,
    onFechar: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var jaDetectou by remember { mutableStateOf(false) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember { BarcodeScanning.getClient() }

    DisposableEffect(Unit) {
        onDispose {
            executor.shutdown()
            scanner.close()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = CameraXPreview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }

                        val imageAnalysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        imageAnalysis.setAnalyzer(executor) { imageProxy ->
                            processarFrameScanner(
                                imageProxy = imageProxy,
                                scanner = scanner,
                                jaDetectou = jaDetectou,
                                onSucesso = { valor ->
                                    if (!jaDetectou) {
                                        jaDetectou = true
                                        ContextCompat.getMainExecutor(ctx).execute {
                                            onCodigoDetectado(valor)
                                        }
                                    }
                                }
                            )
                        }

                        cameraProvider.unbindAll()
                        cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis
                        )
                    } catch (e: Exception) {
                        Log.e("ScannerAoVivo", "Falha ao iniciar câmera", e)
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            },
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.6f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Aponte para o código de barras do produto",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            IconButton(onClick = onFechar) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Fechar scanner",
                    tint = Color.White
                )
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
private fun processarFrameScanner(
    imageProxy: ImageProxy,
    scanner: BarcodeScanner,
    jaDetectou: Boolean,
    onSucesso: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null && !jaDetectou) {
        val inputImage = InputImage.fromMediaImage(
            mediaImage,
            imageProxy.imageInfo.rotationDegrees
        )
        scanner.process(inputImage)
            .addOnSuccessListener { codigos ->
                val valor = codigos.firstOrNull()?.rawValue
                if (!valor.isNullOrBlank()) {
                    onSucesso(valor)
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    } else {
        imageProxy.close()
    }
}

@Composable
fun FluxoStockBox(
    onVoltarParaProdutos: () -> Unit = {}
) {
    var telaAtual by remember { mutableStateOf("cadastro") }

    val listaProdutos = remember {
        mutableStateListOf(
            ProdutoItem(
                codigoBarra = "7890856910898",
                nome = "Cadeira de Escritório Ergonômica",
                quantidade = 25.0,
                estoqueMinimo = ESTOQUE_MINIMO_PADRAO,
                ultimoPrecoCusto = 450.00
            ),
            ProdutoItem(
                codigoBarra = "7896612709034",
                nome = "Mesa de Jantar 6 Lugares",
                quantidade = 8.0,
                estoqueMinimo = ESTOQUE_MINIMO_PADRAO,
                ultimoPrecoCusto = 1200.00
            ),
            ProdutoItem(
                codigoBarra = "7891760844989",
                nome = "Guarda-Roupa Casal 3 Portas",
                quantidade = 22.0,
                estoqueMinimo = ESTOQUE_MINIMO_PADRAO,
                ultimoPrecoCusto = 1850.00
            ),
            ProdutoItem(
                codigoBarra = "7890096078938",
                nome = "Sofá Retrátil 3 Lugares",
                quantidade = 14.0,
                estoqueMinimo = ESTOQUE_MINIMO_PADRAO,
                ultimoPrecoCusto = 2190.00
            )
        )
    }

    when (telaAtual) {
        "lista" -> {
            TelaListaProdutos(
                produtos = listaProdutos,
                onCadastrarProdutoClick = { telaAtual = "cadastro" },
                onEditarProduto = { produtoAtualizado ->
                    val idx = listaProdutos.indexOfFirst {
                        it.codigoBarra == produtoAtualizado.codigoBarra
                    }
                    if (idx >= 0) {
                        listaProdutos[idx] = produtoAtualizado
                    }
                },
                onExcluirProduto = { produtoExcluido ->
                    listaProdutos.removeAll { it.codigoBarra == produtoExcluido.codigoBarra }
                },
                onVoltarClick = { telaAtual = "cadastro" }
            )
        }
        "cadastro" -> {
            TelaCadastroProduto(
                produtosExistentes = listaProdutos,
                onProdutoSalvo = { novoProduto ->
                    listaProdutos.add(0, novoProduto)
                    telaAtual = "lista"
                },
                onGestaoProdutosClick = { telaAtual = "lista" },
                onVoltarClick = onVoltarParaProdutos
            )
        }
    }
}

@Composable
fun LogoStockBox() {
    Image(
        painter = painterResource(id = R.drawable.logostockboxremovebg),
        contentDescription = "Logo StockBox",
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
    )
}

@Composable
fun BotaoMenuStockBox(
    texto: String,
    onClick: () -> Unit,
    corFundo: Color = CorVerde
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = corFundo,
            contentColor = Color.White
        )
    ) {
        Text(
            text = texto,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
    }
}

@Composable
fun TelaListaProdutos(
    produtos: List<ProdutoItem>,
    onCadastrarProdutoClick: () -> Unit = {},
    onEditarProduto: (ProdutoItem) -> Unit = {},
    onExcluirProduto: (ProdutoItem) -> Unit = {},
    onVoltarClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var termoBusca by remember { mutableStateOf("") }
    var feedbackLista by remember { mutableStateOf("") }
    var corFeedback by remember { mutableStateOf(CorVerdeStatus) }
    var abrirScannerBusca by remember { mutableStateOf(false) }

    var produtoEmEdicao by remember { mutableStateOf<ProdutoItem?>(null) }
    var produtoParaExcluir by remember { mutableStateOf<ProdutoItem?>(null) }

    val lancadorPermissaoBusca = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedida ->
        if (concedida) abrirScannerBusca = true
    }

    fun buscarPorScanner() {
        val ok = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (ok) abrirScannerBusca = true
        else lancadorPermissaoBusca.launch(Manifest.permission.CAMERA)
    }

    if (abrirScannerBusca) {
        ScannerAoVivoCamera(
            onCodigoDetectado = { valorLido ->
                termoBusca = valorLido
                abrirScannerBusca = false
            },
            onFechar = { abrirScannerBusca = false }
        )
        return
    }

    val produtosFiltrados = produtos.filter { produto ->
        termoBusca.isBlank() ||
                produto.nome.contains(termoBusca, ignoreCase = true) ||
                produto.codigoBarra.contains(termoBusca, ignoreCase = true)
    }

    val coresCampoBusca = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        cursorColor = CorAzul,
        focusedBorderColor = CorVerde,
        unfocusedBorderColor = CorCinzaTexto,
        focusedLabelColor = CorAzul,
        unfocusedLabelColor = CorCinzaTexto
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LogoStockBox()

        Text(
            text = "Gestão de Produtos",
            fontSize = 15.sp,
            color = CorCinzaTexto
        )

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = termoBusca,
            onValueChange = { termoBusca = it },
            label = { Text("Buscar produto por nome ou código") },
            singleLine = true,
            colors = coresCampoBusca,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Buscar produto",
                    tint = CorCinzaTexto
                )
            },
            trailingIcon = {
                IconButton(onClick = { buscarPorScanner() }) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "Escanear código do produto para buscar",
                        tint = CorAzul
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        BotaoMenuStockBox(
            texto = "CADASTRAR PRODUTO",
            onClick = onCadastrarProdutoClick
        )

        if (feedbackLista.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = feedbackLista,
                color = corFeedback,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (produtosFiltrados.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Nenhum produto localizado",
                    color = CorCinzaTexto,
                    fontSize = 15.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(produtosFiltrados) { item ->
                    CardProduto(
                        produto = item,
                        onEditarClick = { produtoEmEdicao = item },
                        onExcluirClick = { produtoParaExcluir = item }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        BotaoMenuStockBox(
            texto = "VOLTAR",
            onClick = onVoltarClick
        )
    }

    produtoEmEdicao?.let { produto ->
        DialogoEditarProduto(
            produto = produto,
            onDismiss = { produtoEmEdicao = null },
            onSalvarAlteracao = { atualizado ->
                onEditarProduto(atualizado)
                produtoEmEdicao = null
                corFeedback = CorVerdeStatus
                feedbackLista = "Produto '${atualizado.nome}' atualizado com sucesso!"
            }
        )
    }

    produtoParaExcluir?.let { produto ->
        AlertDialog(
            onDismissRequest = { produtoParaExcluir = null },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Excluir Produto",
                    fontWeight = FontWeight.Bold,
                    color = CorAzul
                )
            },
            text = {
                Text(
                    text = "Deseja realmente excluir o produto '${produto.nome}' (Código: ${produto.codigoBarra})?",
                    color = CorCinzaTexto
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onExcluirProduto(produto)
                        produtoParaExcluir = null
                        corFeedback = CorVermelhoStatus
                        feedbackLista = "Produto '${produto.nome}' removido do catálogo."
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CorVermelhoStatus,
                        contentColor = Color.White
                    )
                ) {
                    Text("EXCLUIR", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { produtoParaExcluir = null }) {
                    Text("CANCELAR", color = CorAzul, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun DialogoEditarProduto(
    produto: ProdutoItem,
    onDismiss: () -> Unit,
    onSalvarAlteracao: (ProdutoItem) -> Unit
) {
    var nomeEditado by remember { mutableStateOf(produto.nome) }
    var estoqueMinEditado by remember { mutableStateOf(produto.estoqueMinimo.toInt().toString()) }
    var custoEditado by remember {
        mutableStateOf(String.format("%.2f", produto.ultimoPrecoCusto).replace('.', ','))
    }
    var erroEdicao by remember { mutableStateOf("") }

    val coresCampo = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        cursorColor = CorAzul,
        focusedBorderColor = CorVerde,
        unfocusedBorderColor = CorCinzaTexto,
        focusedLabelColor = CorAzul,
        unfocusedLabelColor = CorCinzaTexto
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = "Editar Produto (${produto.codigoBarra})",
                fontWeight = FontWeight.Bold,
                color = CorAzul
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Saldo atual em estoque: ${produto.quantidade.toInt()} un.",
                    fontSize = 13.sp,
                    color = CorCinzaTexto,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = nomeEditado,
                    onValueChange = { nomeEditado = it },
                    label = { Text("Nome do produto") },
                    singleLine = true,
                    colors = coresCampo,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = estoqueMinEditado,
                    onValueChange = { estoqueMinEditado = it },
                    label = { Text("Estoque mínimo") },
                    singleLine = true,
                    colors = coresCampo,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = custoEditado,
                    onValueChange = { custoEditado = it },
                    label = { Text("Preço de custo (R$)") },
                    singleLine = true,
                    colors = coresCampo,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                if (erroEdicao.isNotEmpty()) {
                    Text(
                        text = erroEdicao,
                        color = CorVermelhoStatus,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val estMin = estoqueMinEditado.replace(",", ".").toDoubleOrNull()
                    val custo = custoEditado.replace(",", ".").toDoubleOrNull() ?: 0.0

                    when {
                        nomeEditado.isBlank() -> erroEdicao = "O nome do produto é obrigatório."
                        estMin == null || estMin < 0.0 -> erroEdicao = "Informe um estoque mínimo válido."
                        else -> {
                            onSalvarAlteracao(
                                produto.copy(
                                    nome = nomeEditado.trim(),
                                    estoqueMinimo = estMin,
                                    ultimoPrecoCusto = custo
                                )
                            )
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CorVerde,
                    contentColor = Color.White
                )
            ) {
                Text("SALVAR", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = CorAzul, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun CardProduto(
    produto: ProdutoItem,
    onEditarClick: () -> Unit = {},
    onExcluirClick: () -> Unit = {}
) {
    val abaixoDoMinimo = produto.quantidade < produto.estoqueMinimo
    val corAlerta = if (abaixoDoMinimo) CorVermelhoStatus else CorVerdeStatus

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditarClick() },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = CorFundoCard),
        border = BorderStroke(1.dp, corAlerta.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = produto.nome,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = CorAzul,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (abaixoDoMinimo) "ABAIXO DO MÍNIMO" else "ESTOQUE OK",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = corAlerta
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Código: ${produto.codigoBarra}",
                    fontSize = 13.sp,
                    color = CorCinzaTexto
                )
                Row {
                    IconButton(
                        onClick = onEditarClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar produto",
                            tint = CorAzul,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onExcluirClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Excluir produto",
                            tint = CorVermelhoStatus,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Saldo: ${produto.quantidade.toInt()} | Mín: ${produto.estoqueMinimo.toInt()}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = corAlerta
                )
                Text(
                    text = "Últ. Custo: R$ ${String.format("%.2f", produto.ultimoPrecoCusto).replace('.', ',')}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CorAzul
                )
            }
        }
    }
}

@Composable
fun TelaCadastroProduto(
    produtosExistentes: List<ProdutoItem> = emptyList(),
    onProdutoSalvo: (ProdutoItem) -> Unit = {},
    onGestaoProdutosClick: () -> Unit = {},
    onVoltarClick: () -> Unit = {}
) {
    val context = LocalContext.current

    var codigoBarra by remember { mutableStateOf("") }
    var nomeProduto by remember { mutableStateOf("") }
    var quantidadeInicial by remember { mutableStateOf("") }
    var estoqueMinimo by remember { mutableStateOf("") }
    var precoCusto by remember { mutableStateOf("") }
    var aviso by remember { mutableStateOf("") }
    var corAviso by remember { mutableStateOf(CorAzul) }
    var codigoJaCadastrado by remember { mutableStateOf(false) }
    var abrirScanner by remember { mutableStateOf(false) }

    fun aoAlterarCodigo(novoCodigo: String, lidoPelaCamera: Boolean = false) {
        codigoBarra = novoCodigo
        val codigoLimpo = novoCodigo.trim()

        if (codigoLimpo.isEmpty()) {
            codigoJaCadastrado = false
            aviso = ""
            return
        }

        val encontrado = produtosExistentes.firstOrNull {
            it.codigoBarra.equals(codigoLimpo, ignoreCase = true)
        }

        if (encontrado != null) {
            codigoJaCadastrado = true
            nomeProduto = encontrado.nome
            quantidadeInicial = encontrado.quantidade.toInt().toString()
            estoqueMinimo = encontrado.estoqueMinimo.toInt().toString()
            precoCusto = String.format("%.2f", encontrado.ultimoPrecoCusto).replace('.', ',')
            corAviso = CorVermelhoStatus
            aviso = "Código '$codigoLimpo' já cadastrado (${encontrado.nome}). Use o módulo de Entrada para movimentar saldo."
        } else {
            if (codigoJaCadastrado) {
                nomeProduto = ""
                quantidadeInicial = ""
                estoqueMinimo = ""
                precoCusto = ""
                aviso = ""
            }
            codigoJaCadastrado = false
            if (lidoPelaCamera) {
                corAviso = CorVerdeStatus
                aviso = "Código lido com sucesso: $codigoLimpo"
            }
        }
    }

    val lancadorPermissaoCamera = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedida ->
        if (concedida) {
            abrirScanner = true
        } else {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
            context.startActivity(intent)
            corAviso = CorVermelhoStatus
            aviso = "Ative a permissão da Câmera nas configurações do app para escanear."
        }
    }

    fun abrirScanner() {
        val permissaoOk = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (permissaoOk) {
            abrirScanner = true
        } else {
            lancadorPermissaoCamera.launch(Manifest.permission.CAMERA)
        }
    }

    if (abrirScanner) {
        ScannerAoVivoCamera(
            onCodigoDetectado = { valorLido ->
                abrirScanner = false
                aoAlterarCodigo(valorLido, lidoPelaCamera = true)
            },
            onFechar = { abrirScanner = false }
        )
        return
    }

    val qtdInformada = quantidadeInicial.replace(",", ".").toDoubleOrNull()
    val estMinInformado = estoqueMinimo.replace(",", ".").toDoubleOrNull()

    val corBordaEstoqueMinimo = when {
        qtdInformada == null || estMinInformado == null -> CorCinzaTexto
        qtdInformada < estMinInformado -> CorVermelhoStatus
        else -> CorVerdeStatus
    }

    // Gera código numérico de 13 dígitos no padrão EAN-13 (789...) com dígito verificador
    fun gerarCodigoEan13Unico(): String {
        var candidato: String
        do {
            val base12 = "789" + (100000000..999999999).random().toString()
            val soma = base12.mapIndexed { idx, ch ->
                val digito = ch.digitToInt()
                if (idx % 2 == 0) digito else digito * 3
            }.sum()
            val digitoVerificador = (10 - (soma % 10)) % 10
            candidato = "$base12$digitoVerificador"
        } while (produtosExistentes.any { it.codigoBarra == candidato })
        return candidato
    }

    val coresCampoTexto = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        cursorColor = CorAzul,
        focusedBorderColor = CorVerde,
        unfocusedBorderColor = CorCinzaTexto,
        focusedLabelColor = CorAzul,
        unfocusedLabelColor = CorCinzaTexto
    )

    val coresEstoqueMinimo = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.Black,
        unfocusedTextColor = Color.Black,
        cursorColor = CorAzul,
        focusedBorderColor = corBordaEstoqueMinimo,
        unfocusedBorderColor = corBordaEstoqueMinimo,
        focusedLabelColor = corBordaEstoqueMinimo,
        unfocusedLabelColor = corBordaEstoqueMinimo
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LogoStockBox()

        Text(
            text = "Cadastro de Produto",
            fontSize = 15.sp,
            color = CorCinzaTexto
        )

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedTextField(
            value = codigoBarra,
            onValueChange = { aoAlterarCodigo(it, lidoPelaCamera = false) },
            label = { Text("Código do produto (digite ou escaneie)") },
            singleLine = true,
            colors = coresCampoTexto,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            trailingIcon = {
                IconButton(onClick = { abrirScanner() }) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "Escanear código de barras",
                        tint = CorAzul
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = nomeProduto,
            onValueChange = { nomeProduto = it },
            label = { Text("Nome do produto") },
            singleLine = true,
            colors = coresCampoTexto,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = quantidadeInicial,
            onValueChange = { quantidadeInicial = it },
            label = { Text("Quantidade inicial") },
            singleLine = true,
            colors = coresCampoTexto,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = estoqueMinimo,
            onValueChange = { estoqueMinimo = it },
            label = { Text("Estoque mínimo") },
            singleLine = true,
            colors = coresEstoqueMinimo,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        if (qtdInformada != null && estMinInformado != null) {
            val abaixoDoMinimo = qtdInformada < estMinInformado
            Text(
                text = if (abaixoDoMinimo) {
                    "Abaixo do estoque mínimo ($estoqueMinimo)"
                } else {
                    "Dentro da quantidade esperada do estoque"
                },
                color = if (abaixoDoMinimo) CorVermelhoStatus else CorVerdeStatus,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(
            value = precoCusto,
            onValueChange = { precoCusto = it },
            label = { Text("Preço de custo inicial (R$)") },
            singleLine = true,
            colors = coresCampoTexto,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        BotaoMenuStockBox(
            texto = "SALVAR REGISTRO",
            onClick = {
                val codigoDigitado = codigoBarra.trim()
                val qtd = quantidadeInicial.replace(",", ".").toDoubleOrNull() ?: 0.0
                val estMin = estoqueMinimo.replace(",", ".").toDoubleOrNull()
                val custo = precoCusto.replace(",", ".").toDoubleOrNull() ?: 0.0

                val existente = if (codigoDigitado.isNotEmpty()) {
                    produtosExistentes.firstOrNull {
                        it.codigoBarra.equals(codigoDigitado, ignoreCase = true)
                    }
                } else {
                    null
                }

                when {
                    existente != null -> {
                        corAviso = CorVermelhoStatus
                        aviso = "Código '$codigoDigitado' já existe (${existente.nome}). Use o módulo de Entrada."
                    }
                    nomeProduto.isBlank() -> {
                        corAviso = CorVermelhoStatus
                        aviso = "Preencha o nome do produto."
                    }
                    qtd <= 0.0 -> {
                        corAviso = CorVermelhoStatus
                        aviso = "A quantidade inicial deve ser maior que zero."
                    }
                    estMin == null || estMin < 0.0 -> {
                        corAviso = CorVermelhoStatus
                        aviso = "Preencha um estoque mínimo válido."
                    }
                    else -> {
                        val codigoFinal = codigoDigitado.ifBlank { gerarCodigoEan13Unico() }
                        onProdutoSalvo(
                            ProdutoItem(
                                codigoBarra = codigoFinal,
                                nome = nomeProduto.trim(),
                                quantidade = qtd,
                                estoqueMinimo = estMin,
                                ultimoPrecoCusto = custo
                            )
                        )
                    }
                }
            }
        )

        Button(
            onClick = onGestaoProdutosClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(4.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = CorAzul,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = Icons.Default.Inventory2,
                contentDescription = "Gestão de Produtos"
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "GESTÃO DE PRODUTOS",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        BotaoMenuStockBox(
            texto = "VOLTAR",
            onClick = onVoltarClick
        )

        if (aviso.isNotEmpty()) {
            Text(
                text = aviso,
                color = corAviso,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun TelaCadastroProdutoPreview() {
    TelaCadastroProduto()
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun TelaListaProdutosPreview() {
    TelaListaProdutos(
        produtos = listOf(
            ProdutoItem("7890856910898", "Cadeira de Escritório Ergonômica", 25.0, ESTOQUE_MINIMO_PADRAO, 450.00),
            ProdutoItem("7896612709034", "Mesa de Jantar 6 Lugares", 8.0, ESTOQUE_MINIMO_PADRAO, 1200.00)
        )
    )
}
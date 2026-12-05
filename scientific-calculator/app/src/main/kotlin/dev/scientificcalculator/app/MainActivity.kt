package dev.scientificcalculator.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.scientificcalculator.math.MathError
import dev.scientificcalculator.math.MathResult
import dev.scientificcalculator.math.evaluator.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFB5D6FF),
                secondary = Color(0xFFBCC6DC),
                background = Color(0xFF111827),
                surface = Color(0xFF111827)
            )) {
                Surface(modifier = Modifier.fillMaxSize()) { CalculatorScreen() }
            }
        }
    }
}

@Composable
private fun CalculatorScreen() {
    var expression by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf("0") }
    var modeName by rememberSaveable { mutableStateOf("DEG") }
    var format by rememberSaveable { mutableStateOf("Decimal") }
    var busy by remember { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    fun calculate() {
        if (busy || expression.isBlank()) return
        val input = expression
        val angle = AngleMode.valueOf(modeName)
        val display = format
        busy = true
        scope.launch {
            try {
                val evaluated = withContext(Dispatchers.Default) { MathEngine.evaluate(input, angle) }
                when (evaluated) {
                    is MathResult.Success -> {
                        error = false
                        result = render(evaluated.value, display)
                    }
                    is MathResult.Error -> {
                        error = true
                        result = when (evaluated.type) {
                            MathError.DivisionByZero -> "Divisão por zero"
                            MathError.DomainError -> "Operação fora do domínio"
                            MathError.SyntaxError -> "Expressão inválida"
                            MathError.Overflow -> "Limite numérico excedido"
                            MathError.InvalidInput -> "Entrada inválida"
                        }
                    }
                }
            } finally {
                busy = false
            }
        }
    }
    val keys = listOf(
        listOf("sin" to "sin(", "cos" to "cos(", "tan" to "tan(", "π" to "π"),
        listOf("asin" to "asin(", "acos" to "acos(", "atan" to "atan(", "e" to "e"),
        listOf("√" to "sqrt(", "∛" to "cbrt(", "log" to "log(", "ln" to "ln("),
        listOf("x²" to "²", "xʸ" to "^", "(" to "(", ")" to ")"),
        listOf("Limpar" to "AC", "Apagar" to "DEL", "%" to "%", "÷" to "÷"),
        listOf("7" to "7", "8" to "8", "9" to "9", "×" to "×"),
        listOf("4" to "4", "5" to "5", "6" to "6", "−" to "-"),
        listOf("1" to "1", "2" to "2", "3" to "3", "+" to "+"),
        listOf("0" to "0", "." to ".", "," to ",", "=" to "=")
    )
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall)
        Text("Unidade angular", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (mode in AngleMode.entries) {
                FilterChip(selected = modeName == mode.name, enabled = !busy,
                    onClick = { modeName = mode.name }, label = { Text(mode.name) })
            }
        }
        OutlinedTextField(
            value = expression,
            onValueChange = { if (it.length <= 8192) expression = it },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().testTag("expressao"),
            label = { Text("Expressão") },
            placeholder = { Text("Ex.: sin(30) + 2^3") },
            minLines = 1,
            maxLines = 3
        )
        Text("Resultado", style = MaterialTheme.typography.labelMedium)
        Text(result, modifier = Modifier.testTag("resultado"), color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (item in listOf("Decimal", "Fração", "SCI", "ENG")) {
                FilterChip(selected = format == item, enabled = !busy, onClick = { format = item },
                    label = { Text(item) })
            }
        }
        if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        for (row in keys) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((label, token) in row) {
                    Button(
                        modifier = Modifier.weight(1f),
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 10.dp),
                        onClick = {
                            when (token) {
                                "AC" -> { expression = ""; result = "0"; error = false }
                                "DEL" -> expression = expression.dropLast(1)
                                "=" -> calculate()
                                else -> if (expression.length + token.length <= 8192) expression += token
                            }
                        }
                    ) { Text(label) }
                }
            }
        }
        Text("Digite funções adicionais no campo: sinh(x), root(n,x), polar(x,y), rect(r,θ), dms(d,m,s). Use ponto decimal e vírgula entre argumentos.",
            style = MaterialTheme.typography.bodySmall)
        Text("Versão de teste • Funciona sem internet", style = MaterialTheme.typography.labelSmall)
    }
}

private fun render(value: Value, format: String): String = when (value) {
    is Value.Scalar -> when (format) {
        "Fração" -> value.exact?.toImproperString() ?: value.decimal.stripTrailingZeros().toString()
        "SCI" -> Notation.scientific(value)
        "ENG" -> Notation.engineering(value)
        else -> value.decimal.stripTrailingZeros().toString()
    }
    is Value.Polar -> "r = ${value.radius}; θ = ${value.angle} ${value.mode}"
    is Value.Rectangular -> "x = ${value.x}; y = ${value.y}"
    is Value.Dms -> (if (value.negative) "-" else "") + "${value.degrees}° ${value.minutes}′ ${value.seconds}″"
}

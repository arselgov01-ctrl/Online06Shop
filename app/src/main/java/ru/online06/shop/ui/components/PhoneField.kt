package ru.online06.shop.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import ru.online06.shop.ui.theme.ProductCardShape
import ru.online06.shop.util.PhoneMask

/**
 * Поле телефона с маской «+7 (928) 930-06-06».
 *
 * В самом поле лежат только 10 цифр номера, а скобки, пробелы и дефисы рисует
 * VisualTransformation. Поэтому курсор не прыгает и цифры всегда встают по порядку
 * (раньше текст с маской переписывался на каждый символ, и курсор оказывался посередине).
 *
 * @param value сохранённый номер: «+7 (928) 930-06-06» или пусто
 * @param onValueChange получает новый сохраняемый номер в том же формате
 */
@Composable
fun PhoneField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    errorText: String? = null,
    isError: Boolean = errorText != null
) {
    val digits = PhoneMask.nationalDigits(value)

    OutlinedTextField(
        value = digits,
        onValueChange = { typed ->
            val cleaned = typed.filter { it.isDigit() }
            // Номер уже полный, а пользователь добавил ещё цифру: игнорируем.
            val extraDigit = digits.length == 10 && cleaned.length == 11 && cleaned.startsWith(digits)
            if (!extraDigit) onValueChange(PhoneMask.fromInput(typed))
        },
        label = { Text(text = label) },
        placeholder = placeholder?.let { { Text(text = it) } },
        isError = isError,
        supportingText = errorText?.let { { Text(text = it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        visualTransformation = PhoneVisualTransformation,
        shape = ProductCardShape,
        modifier = modifier
    )
}

/** Рисует маску поверх 10 цифр и пересчитывает позицию курсора между цифрами и маской. */
private object PhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val masked = PhoneMask.maskFor(text.text)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = PhoneMask.maskOffset(masked, offset)
            override fun transformedToOriginal(offset: Int): Int =
                PhoneMask.digitsBeforeMaskOffset(masked, offset).coerceAtMost(text.text.length)
        }
        return TransformedText(AnnotatedString(masked), mapping)
    }
}

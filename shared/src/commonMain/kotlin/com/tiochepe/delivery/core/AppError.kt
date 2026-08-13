package com.tiochepe.delivery.core

sealed interface AppError {
    data object NoConnection : AppError
    data object Timeout : AppError
    data object PermissionDenied : AppError
    data object SessionExpired : AppError
    data object MissingProfile : AppError
    data object InactiveUser : AppError
    data object InvalidCredentials : AppError
    data object InvalidRole : AppError
    data object EmptyResponse : AppError
    data object ServerError : AppError
    data object ProductUnavailable : AppError
    data object EmptyOrder : AppError
    data object DuplicateProduct : AppError
    data object DuplicateOrder : AppError
    data object InvalidQuantity : AppError
    data object InvalidTransition : AppError
    data class NotFound(val resource: String) : AppError
    data class Validation(val message: String) : AppError
}

fun AppError.toUserMessage(): String = when (this) {
    AppError.NoConnection -> "No se pudo conectar. Revisa tu conexi\u00F3n e int\u00E9ntalo nuevamente."
    AppError.Timeout -> "La operaci\u00F3n tard\u00F3 demasiado. Puedes reintentar."
    AppError.PermissionDenied -> "No tienes permiso para realizar esta acci\u00F3n."
    AppError.SessionExpired -> "Inicia sesi\u00F3n para continuar."
    AppError.MissingProfile -> "No se encontr\u00F3 el perfil del usuario."
    AppError.InactiveUser -> "La cuenta se encuentra inactiva."
    AppError.InvalidCredentials -> "Correo o contrase\u00F1a incorrectos."
    AppError.InvalidRole -> "La cuenta no tiene un rol v\u00E1lido."
    AppError.EmptyResponse -> "No hay datos para mostrar."
    AppError.ServerError -> "Ocurri\u00F3 un problema. Int\u00E9ntalo nuevamente."
    AppError.ProductUnavailable -> "El producto no est\u00E1 disponible."
    AppError.EmptyOrder -> "El pedido no tiene productos."
    AppError.DuplicateProduct -> "El producto ya est\u00E1 en el carrito."
    AppError.DuplicateOrder -> "Este pedido ya fue confirmado."
    AppError.InvalidQuantity -> "La cantidad debe ser mayor que cero."
    AppError.InvalidTransition -> "El cambio de estado no est\u00E1 permitido."
    is AppError.NotFound -> "No se encontr\u00F3 el recurso solicitado."
    is AppError.Validation -> message
}

# PIX-fertas

PIX-fertas es un catálogo Android de ofertas de videojuegos y accesorios, desarrollado en Kotlin con vistas XML.

## Qué hicimos

- Diseñamos una pantalla de acceso oscura y formularios de registro y recuperación de contraseña en español.
- Integramos Firebase Authentication para crear cuentas con correo y contraseña, recuperar la contraseña, mantener la sesión y cerrarla. El acceso con Google usa Credential Manager.
- Armamos un catálogo con dos tiendas web y dos locales de Juliaca. Cada ficha muestra qué vende la tienda, su URL o ubicación y dos productos con sus precios antes y durante la oferta. Todo el catálogo contiene datos de demostración.
- Compilamos e instalamos el APK de depuración. Con Firebase Emulator probamos el registro, el acceso al catálogo, la sesión persistente, el cierre de sesión y el cambio de contraseña mediante un enlace de recuperación.

## Qué falta

- Crear el proyecto de Firebase, registrar la app Android y colocar su configuración local según la guía de abajo.
- Probar el inicio de sesión con una cuenta real de Google y verificar la entrega del correo de recuperación desde el proyecto Firebase definitivo.
- Confirmar las tiendas, direcciones, productos y precios reales cuando llegue el momento de reemplazar el catálogo de demostración.

## Preguntas para la próxima revisión

- ¿Qué tiendas web y qué locales de Juliaca queremos mostrar primero?
- ¿Qué productos y precios están confirmados, y quién revisará cuándo vence cada oferta?
- ¿Qué cuenta administrará Firebase y qué correo usaremos como contacto de soporte?

## Abrir y compilar

Abre esta carpeta como un proyecto independiente en Android Studio y sincroniza Gradle. Utiliza un SDK de compilación 37 y un dispositivo con Android 8.1 o posterior. El proyecto se puede instalar y recorrer antes de conectar Firebase. En ese estado la interfaz indica que el servicio aún está pendiente de configurar.

```powershell
.\gradlew.bat :app:assembleDebug
```

El APK de prueba se genera en `app/build/outputs/apk/debug/app-debug.apk`.

El proyecto funciona sin archivos `.env`. Git excluye las variables locales, `local.properties`, los almacenes de claves y `google-services.json`. Cada integrante configura Firebase y el SDK en su propia computadora.

## Activar Firebase con el plan gratuito Spark

1. Crea un proyecto en [Firebase Console](https://console.firebase.google.com/) y mantenlo en el plan **Spark**, sin asociar un medio de pago. Authentication admite Google y correo con contraseña en este plan. El límite de recuperación publicado es de 150 correos diarios. [Planes de Firebase](https://firebase.google.com/docs/projects/billing/firebase-pricing-plans) · [Límites de Authentication](https://firebase.google.com/docs/auth/limits)
2. Agrega una app Android con el nombre de paquete **`com.devisalonso.pixfertas`**.
3. Ejecuta `.\gradlew.bat :app:signingReport` en esta carpeta y agrega en **Configuración del proyecto → Tus apps** el **SHA-1** de la variante `debug`. Agrega también el SHA-256 que muestra el reporte. Usa el reporte de la computadora o clave de firma con la que generarás el APK.
4. En **Authentication → Método de acceso**, habilita **Correo electrónico/contraseña** y **Google**. Cuando Firebase pida un correo de asistencia para Google, selecciona una cuenta habilitada en el proyecto.
5. Descarga el `google-services.json` actualizado desde la configuración de tu app Android y colócalo exactamente en `app/google-services.json`. Descárgalo después de habilitar Google y añadir las huellas. Gradle detecta el archivo automáticamente al volver a compilar. [Integración de Google con Firebase](https://firebase.google.com/docs/auth/android/google-signin)
6. Ejecuta la app en un teléfono o emulador con Google Play Services. Crea una cuenta de correo de prueba y comprueba que aparezca el catálogo. Cierra sesión y usa **¿Olvidaste tu contraseña?** para comprobar el enlace. Después prueba **Iniciar sesión con Google**, vuelve a abrir la app y verifica que conserve la sesión.

## Organización

- `ui/AuthActivity.kt` muestra los formularios y valida sus campos. Las pantallas comparten una sola actividad y respetan el botón Atrás.
- `ui/AuthViewModel.kt` mantiene el estado de autenticación y traduce los errores a mensajes en español.
- `auth/FirebaseAuthRepository.kt` llama a Firebase Authentication y escucha cambios de sesión.
- `auth/GoogleSignIn.kt` obtiene la credencial de Google mediante Credential Manager y la entrega al flujo de Firebase.
- `ui/CatalogView.kt` organiza las tiendas web y los locales con tarjetas y ofertas de ejemplo.
- `res/layout`, `res/values` y `res/drawable` contienen la interfaz y los recursos.

La estructura sigue las prácticas de Kotlin, recursos XML, validación de campos y manejo de sesión de los capítulos del curso. En el punto donde el capítulo 16 abre el selector de Google, la app usa la integración vigente de Android. El token de Google se canjea por una sesión Firebase, como en el flujo del capítulo. [Credential Manager en Android](https://developer.android.com/identity/sign-in/credential-manager-siwg-implementation)

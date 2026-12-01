# Mejoras sencillas y preparación de la sustentación

Fecha: 26 de octubre de 2026.

## Qué se mantiene de la guía

La sección III de la guía final pide Java, JSP, Servlets, MVC, ORM, control de acceso, listados y CRUD,
menú, un proceso transaccional empresarial y un framework del lado del cliente. Se mantienen las capas,
Hibernate, Bootstrap y el proceso cita → atención → cobro. Estas tres mejoras no agregan dependencias ni tablas
(el plan de tratamiento con cuotas, agregado después, sí suma tres tablas: ver el README).

Fuentes locales: `01 Sílabo y guías/2026-1 Guia de producto academico final - DA.pdf` y
`01 Sílabo y guías/Rúbrica de Producto Academico Final - DA.pdf`, en la carpeta superior al proyecto.
La guía está rotulada 2026-I: confirmar con el docente que es la aplicable a 2026-II.

## Cambios y cómo explicarlos

### 1. Cuenta desactivada con sesión abierta

Antes, el filtro comprobaba los datos guardados al iniciar sesión. Ahora consulta el estado actual
de la cuenta antes de permitir una solicitud privada. Si está desactivada, desapareció o cambió de rol,
invalida la sesión y muestra el login. En odontólogos también revisa su ficha activa y su identificación.

Frase para explicar: «Autenticarse es demostrar quién soy; autorizar es comprobar si todavía tengo permiso».
El filtro decide si la solicitud continúa; AutenticacionNegocio realiza la comprobación y UsuarioDAO consulta
con JPA. Son condiciones `if` y consultas de las clases existentes. El coste es una consulta adicional
por solicitud privada (dos para odontólogos). No cierra una pantalla ya dibujada: actúa en la siguiente solicitud.
El cambio de contraseña por sí solo no revoca sesiones existentes.

### 2. Un paciente no puede estar en dos citas a la vez

Al agendar o reprogramar se consultan las citas del paciente para ese día. Se reutiliza ReglasCita.cruce,
que ya revisaba los intervalos del odontólogo. Las canceladas y las inasistencias no ocupan horario;
dos citas contiguas sí están permitidas. Al reprogramar se excluye la propia cita.

La transacción bloquea primero al odontólogo, después al paciente y finalmente la cita cuando existe.
El paciente se bloquea antes de comprobar los cruces para que dos reservas suyas se revisen por turnos.
Frase para explicar: «La consulta busca el cruce y la transacción mantiene juntas la comprobación y la reserva».
Esta amplía la regla de agenda; debe reflejarse en los requerimientos y el manual del informe final.

### 3. Instalación sin perder información por error

El README advierte que el script de esquema borra las tablas. Solo sirve para instalar o reiniciar una demo.
Actualizar el WAR no requiere volver a ejecutar los scripts. No se modificó ni se reinició ninguna base.

## Pruebas en una base de demostración

El 1·12·2026 la prueba final automática (48 de 48) verificó la baja con sesión abierta, la reactivación, el acceso
de los tres roles, el paciente ocupado y el proceso principal. Los demás casos de la tabla se prueban a mano.

Estas son instrucciones de verificación, no evidencias de pruebas ya ejecutadas.
Usar datos ficticios y dos navegadores o perfiles distintos; dos pestañas comparten sesión.

| Caso | Pasos | Resultado esperado |
|---|---|---|
| Baja con sesión abierta | Entrar como recepción en un navegador; desactivar esa cuenta como admin en otro; navegar desde recepción | Regresa al login sin ejecutar la acción |
| Reactivación | Reactivar la cuenta y volver a iniciar sesión | Puede trabajar otra vez |
| Acceso normal | Entrar con cada uno de los tres roles activos | Conserva sus módulos permitidos |
| Paciente ocupado | Agendar para un paciente; intentar otra cita superpuesta con otro odontólogo disponible | Mensaje de cruce del paciente |
| Reprogramación | Mover una cita a una hora ocupada del mismo paciente con otro odontólogo | Se rechaza y conserva la cita original |
| Citas contiguas | Primera cita 10:00–10:30; segunda 10:30–11:00 | Se permite si el odontólogo está disponible |
| Reservas simultáneas | Dos recepcionistas reservan al mismo paciente a la misma hora con odontólogos diferentes | Solo una reserva se guarda |
| Reprogramaciones simultáneas | Dos recepcionistas mueven dos citas del mismo paciente con distintos odontólogos al mismo horario | Solo una se guarda; la otra informa el cruce |
| Proceso principal | Agendar → atender → cobrar → descargar constancia | Datos y total consistentes; no permite doble cobro |

`mvn test` prueba reglas sin conectar a SQL Server. Estas pruebas no demuestran el comportamiento de los
bloqueos en la base ni sustituyen la demo en Tomcat. Registrar fecha, resultado y captura al ejecutar la tabla.

Verificación realizada el 26/10/2026: `mvn package` terminó correctamente, con 216 pruebas aprobadas
(incluidas 8 nuevas de vigencia de cuenta), ninguna fallida ni omitida, y generó `target/OdontoCitaWeb.war`.

## Preparación según la rúbrica (20 puntos)

| Criterio | Puntos máximos | Preparación concreta |
|---|---:|---|
| Presentación del tema | 3 | Explicar el problema del consultorio, tecnologías, alcance y limitaciones |
| Dominio del tema | 5 | Seguir una solicitud desde JSP y Servlet hasta negocio y DAO; explicar una transacción y permisos |
| Uso del tiempo | 2 | Ensayar con el tiempo que indique el docente |
| Recursos de exposición | 3 | Mostrar un diagrama legible y una demo del proceso completo |
| Organización y estructura | 4 | Seguir el orden del informe y repartir partes entre integrantes reales |
| Funcionamiento | 3 | Ejecutar la tabla de pruebas y guardar evidencias reales |

Distribución sugerida del tiempo de exposición: 15 % problema y alcance, 20 % diseño,
45 % demostración y 20 % conclusiones y preguntas. Ajustar al tiempo asignado por el docente.

Preguntas para practicar:

- ¿Qué hace MVC? El Servlet recibe la solicitud, negocio aplica las reglas, DAO accede a datos y JSP muestra el resultado.
- ¿Qué aporta el ORM? Relaciona las clases Java con las tablas y permite consultar mediante JPA.
- ¿Por qué una transacción? El pago y el estado pagado deben confirmarse juntos o deshacerse juntos.
- ¿Por qué baja lógica? Conserva las relaciones y el historial de citas y cobros.
- ¿Qué limita el sistema? Tiene tres roles fijos y cobra el total; no permite editar ni anular un cobro registrado.

## Antes de entregar

- Actualizar los requerimientos y el manual con la validación de cruces del paciente y la baja de sesiones.
- Completar datos reales del consultorio, fecha y evidencias de participación; no inventar entrevistas ni commits.
- Mantener el informe en Arial 11, interlineado 1.5, hasta 50 páginas, resumen de 100 a 250 palabras y referencias APA 6.
- Mantener la estructura completa: carátula, resumen, introducción, datos informativos, planificación,
  análisis y diseño, resultados con diagramas y manual, conclusiones, referencias y anexos.
- Preparar nuevamente `ProyectoFinal-Grupo01.zip` con las fuentes actualizadas y los scripts una vez revisados los cambios.
  El ZIP anterior y el informe Word no se actualizaron en esta mejora.
- Guardar evidencia del contacto con el consultorio y de la entrega de una copia del informe.

/* ============================================================
   BML Academias - interações mínimas de interface
   ============================================================ */

/**
 * Confirmação antes de enviar formulários de ações sensíveis.
 * Uso: <form data-confirm="Deseja realmente desativar?"> ... </form>
 */
document.addEventListener('submit', (evento) => {
    const mensagem = evento.target.dataset.confirm;
    if (mensagem && !window.confirm(mensagem)) {
        evento.preventDefault();
    }
});

/** Guarda el token de sesión en el navegador para que la sesión sobreviva al recargar la página. */
const KEY = 'nexo.token'

export const tokenStorage = {
  get: () => localStorage.getItem(KEY),
  set: (token: string) => localStorage.setItem(KEY, token),
  clear: () => localStorage.removeItem(KEY),
}

import { HttpErrorResponse } from '@angular/common/http';

export function apiError(error: unknown, conflict = 'A operação conflita com o estado atual do registro.'): string {
  if (!(error instanceof HttpErrorResponse)) return 'Não foi possível concluir a operação.';
  switch (error.status) {
    case 0: return 'Não foi possível conectar ao servidor. Tente novamente.';
    case 400: return 'Dados inválidos. Confira os campos e tente novamente.';
    case 401: return 'Sua sessão expirou. Entre novamente.';
    case 403: return 'Você não tem permissão para esta operação.';
    case 404: return 'Registro não encontrado.';
    case 409: return conflict;
    case 413: return 'O arquivo excede o limite permitido.';
    case 502:
    case 503:
    case 504: return 'Serviço temporariamente indisponível. Tente novamente.';
    default: return 'Não foi possível concluir a operação.';
  }
}

import { ref } from 'vue'

export interface ToastMessage {
  /** Names the object: "+33 1 99 ajouté à la liste partagée". */
  text: string
  /** Reverts the action. The toast then shows "Annuler". */
  undo?: () => void
}

interface QueuedToast extends ToastMessage {
  id: number
}

// One queue per page, rendered by the single <Toast /> of the layout. Only user
// actions in the browser push to it, so the module state is never written on the server.
const toasts = ref<QueuedToast[]>([])
let nextId = 0

export function useToast() {
  function show(message: ToastMessage) {
    toasts.value.push({ ...message, id: nextId++ })
  }

  function dismiss(id: number) {
    toasts.value = toasts.value.filter(toast => toast.id !== id)
  }

  return { toasts, show, dismiss }
}

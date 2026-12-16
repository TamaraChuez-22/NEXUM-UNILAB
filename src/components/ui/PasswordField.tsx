import { useState } from 'react'
import type { ComponentPropsWithRef } from 'react'
import { Eye, EyeOff, Lock } from 'lucide-react'
import { Input } from './Input.tsx'
import { Button } from './Button.tsx'

type InputProps = ComponentPropsWithRef<typeof Input>

/**
 * Se reutilizan las propiedades reales de Input, salvo las que este campo
 * controla por su cuenta: `type` (alterna entre password y text) y `endSlot`
 * (aquí va el botón del ojo). `label` pasa a ser opcional.
 */
type PasswordFieldProps = Omit<InputProps, 'type' | 'endSlot' | 'label'> & {
  /** Etiqueta visible. Por defecto, "Contraseña". */
  label?: string
}

/**
 * Campo de contraseña con botón de mostrar u ocultar.
 *
 * - Solo alterna el atributo `type` del mismo <input>: no lo recrea, así que
 *   el valor escrito, el cursor y el foco no se pierden.
 * - No guarda la contraseña en ningún sitio. El estado interno es solo
 *   "visible" o "oculta".
 * - El botón es type="button": Enter dentro del campo envía el formulario,
 *   no activa el ojo.
 */
export function PasswordField({
  label = 'Contraseña',
  autoComplete = 'current-password',
  iconStart = <Lock size={18} />,
  disabled,
  ...rest
}: PasswordFieldProps) {
  const [visible, setVisible] = useState(false)

  return (
    <Input
      {...rest}
      label={label}
      iconStart={iconStart}
      disabled={disabled}
      type={visible ? 'text' : 'password'}
      autoComplete={autoComplete}
      autoCapitalize="none"
      spellCheck={false}
      endSlot={
        <Button
          type="button"
          variant="ghost"
          size="sm"
          disabled={disabled}
          aria-label={visible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
          iconStart={visible ? <EyeOff size={18} /> : <Eye size={18} />}
          onClick={() => setVisible((actual) => !actual)}
        />
      }
    />
  )
}
"use client"

import * as z from 'zod'
import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from "react-hook-form"
import { Form } from "@/components/ui/form"
import InputElement from "@/components/forms/util/FormElements"
import { Button } from "@/components/ui/button"
//import Link from "next/link"
//import { Dispatch, SetStateAction } from 'react'

const formSchema = z.object({
  roomId: z.string().length(5, {
     message: "Join code must be 5 characters"
  })
})

export default function JoinRoomForm({
    handleFormSubmit
}: {
    handleFormSubmit: (inputRoomId: string) => void
}) {

    const form = useForm<z.infer<typeof formSchema>>({
        resolver: zodResolver(formSchema),
        defaultValues: {
            roomId: ""
        }
    })

    const onSubmit = async (values: z.infer<typeof formSchema>) => {
        try {
            console.log("values from submit:")
            console.log(values)
            handleFormSubmit(values.roomId)
        } catch (error) {
            console.log(error);
        }   
    }

    return (
        <Form {...form}>
            <form onSubmit={form.handleSubmit(onSubmit)}>
                <h2 className="mb-4">Enter the room ID:</h2>
                <InputElement
                    name="roomId"
                    placeholder="*****"
                    isOptional={false}
                />
                <Button type="submit" className="mt-4">Join</Button>
            </form>
        </Form>
    )

}
'use client'

import Editor from '@monaco-editor/react';
import { useState, useRef, useEffect } from "react"
import * as monaco from 'monaco-editor';
import { LANGUAGE_VERSIONS, CODE_SNIPPETS, LANGUAGE_ABBREVIATIONS, Language } from '@/components/constants';
import { useTheme } from "next-themes"
import clsx from "clsx"
import { useMutation } from '@tanstack/react-query'
import { IoMdPerson } from "react-icons/io"

// v these are for the language dropdown
import { Button } from "@/components/ui/button"
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
  DropdownMenuShortcut
} from "@/components/ui/dropdown-menu"

// v for post request error
import { Toaster } from "@/components/ui/sonner"
import { toast } from 'sonner'

import SockJS from 'sockjs-client'
import { Client, IMessage } from '@stomp/stompjs'

import ResponsiveDialog from '@/components/ResponsiveDialog';
import JoinRoomForm from '@/components/forms/JoinRoomForm';

const languages = Object.entries(LANGUAGE_VERSIONS) as [Language, string][]

export default function Page() {

    const { theme } = useTheme()
    const editorRef = useRef<monaco.editor.IStandaloneCodeEditor | null>(null)
    const stompClientRef = useRef<Client | null>(null)

    const [mounted, setMounted] = useState(false)
    const [value, setValue] = useState("")
    const [language, setLanguage] = useState<Language>("javascript")
    const [connectedUsers, setConnectedUsers] = useState<string[]>([])
    const [isJoinRoomOpen, setIsJoinRoomOpen] = useState(false)
    const debounceRef = useRef<ReturnType<typeof setTimeout> | null>(null);

    const onMount = (editor: monaco.editor.IStandaloneCodeEditor) => {
        editorRef.current = editor;
        editor.focus()
    }

    useEffect( () => {
        setMounted(true)
        return () => {
            if (stompClientRef.current) {
                stompClientRef.current.deactivate()
                stompClientRef.current = null
            }
        }
    }, [])

    const languagesDropdown = languages.map(([lng, version]) => {
        return (
            <DropdownMenuItem 
            key={lng} 
            onSelect={() => { changeLanguage(lng) } } 
            className={clsx(lng === language && "text-blue-400")}
            >
                {LANGUAGE_ABBREVIATIONS[lng]}
                <DropdownMenuShortcut>{version}</DropdownMenuShortcut>
            </DropdownMenuItem>
        )
    })

    const changeLanguage = (language: Language) => {
        setLanguage(language)
        setValue(CODE_SNIPPETS[language])
    }

    const {data:output, isPending:loading, isError:error, mutate} = useMutation({
        mutationFn: async ({input}: {input: string}) => {
            const response = await fetch("http://localhost:8080/collab/code/execute", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    language: language,
                    version: LANGUAGE_VERSIONS[language],
                    files: [
                        {
                            content: input
                        }
                    ]
                }),
                credentials: "include"
            })
            if (!response.ok) {
                const payload = await response.text()
                throw new Error(payload)
            }
            //const {run: result} = await response.json()
            const json = await response.json()
            console.log(json)
            if (json.run.stderr) {
                throw new Error(json.run.output)
            }
            return json.run.output
        },
        onError: (e: any) => {
            toast.error(e?.message ?? "Unable to execute code")
        }
    })

    function handleExecute() {
        if (!editorRef || !editorRef.current) {
            return
        }
        mutate({input: editorRef.current.getValue()})
    }

    // ********************************************

    const {mutate:uploadMutate} = useMutation({
        mutationFn: async ({input}: {input: string}) => {
            const response = await fetch("http://localhost:8080/collab/code/upload", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    language: language,
                    version: LANGUAGE_VERSIONS[language],
                    files: [
                        {
                            content: input
                        }
                    ]
                }),
                credentials: "include"
            })
            if (!response.ok) {
                const payload = await response.text()
                throw new Error(payload)
            }
            console.log("success upload?")
        },
        onError: (e: any) => {
            toast.error(e?.message ?? "Unable to upload file")
        }
    })

    function handleUpload() {
        if (!editorRef || !editorRef.current) {
            return
        }
        uploadMutate({input: editorRef.current.getValue()})
    }

    const outputClasses = clsx("border-3", "rounded-md", "h-1/2", "md:h-full", "w-full", "md:w-1/2", mounted && theme === "light" && "bg-stone-100", mounted && theme === "dark" && "bg-gray-800", 
        "p-4", "overflow-x-auto", error && "border-red-400", !error && !loading && "border-green-400", loading && "border-white")
    
    const outputBoxResult = (): string => {
        if (output) {
            return output
        }
        if (error) {
            return "Failed to run code"
        }
        return ""
    }

    // *************************

    const {data:createdRoomId, mutate:createRoomMutate} = useMutation({
        mutationFn: async () => {
            const response = await fetch("http://localhost:8080/collab/start-room", {
                method: "GET",
                headers: {
                    "Content-Type": "application/json"
                },
                credentials: "include"
            })
            if (!response.ok) {
                const payload = await response.text()
                throw new Error(payload)
            }

            const json = await response.json()
            const roomId: string = json.roomId

            console.log("Successfully created room? with json response:")
            console.log(json)

            const socket: WebSocket = new SockJS("http://localhost:8080/ws-code-collab")
            const client = new Client({
                webSocketFactory: () => socket,
                reconnectDelay: 5000,
                onConnect: () => {
                    client.subscribe(`/topic/collab/${roomId}`, (message: IMessage) => {
                        const response = JSON.parse(message.body)
                        console.log("Received websocket response [1]:")
                        console.log(response)
                        if (response.language && response.input) {
                            setLanguage(response.language)
                            setValue(response.input)
                        }
                        if (response.newlyJoined) {
                            toast.info(response.newlyJoined + " has joined the room")
                        }
                        if (response.members) {
                            setConnectedUsers(response.members)
                        }
                    })
                    client.publish({
                        destination: "/app/collab/join-room",
                        body: JSON.stringify({
                            roomId: roomId
                        })
                    })
                },
                onStompError: (frame) => {
                    console.error("Broker error", frame)
                },
                onDisconnect: () => {
                    toast.info("You have disconnected from the room")
                    setConnectedUsers([])
                },
            })

            stompClientRef.current = client
            client.activate()

            return roomId
        },
        onError: (e: any) => {
            toast.error(e?.message ?? "Unable to create room")
        }
    })
    const {data:joinedRoomId, mutate:joinRoomMutate} = useMutation({
        mutationFn: async (inputRoomId: string) => {
            const response = await fetch("http://localhost:8080/collab/join-existing-room", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify({
                    roomId: inputRoomId
                }),
                credentials: "include"
            })
            if (!response.ok) {
                const payload = await response.text()
                throw new Error(payload)
            }

            console.log("Successfully joined room " + inputRoomId + "!")

            const socket: WebSocket = new SockJS("http://localhost:8080/ws-code-collab")
            const client = new Client({
                webSocketFactory: () => socket,
                reconnectDelay: 5000,
                onConnect: () => {
                    client.subscribe(`/topic/collab/${inputRoomId}`, (message: IMessage) => {
                        const response = JSON.parse(message.body)
                        console.log("Received websocket response [2]:")
                        console.log(response)
                        if (response.language && response.input) {
                            setLanguage(response.language)
                            setValue(response.input)
                        }
                        if (response.newlyJoined) {
                            toast.info(response.newlyJoined + " has joined the room")
                        }
                        if (response.members) {
                            setConnectedUsers(response.members)
                        }
                    })
                    client.publish({
                        destination: "/app/collab/join-room",
                        body: JSON.stringify({
                            roomId: inputRoomId
                        })
                    })
                },
                onStompError: (frame) => {
                    console.error("Broker error", frame)
                },
                onDisconnect: () => {
                    toast.info("You have disconnected from the room")
                    setConnectedUsers([])
                },
            })

            stompClientRef.current = client
            client.activate()

            return inputRoomId
        },
        onError: (e: any) => {
            toast.error(e?.message ?? "Unable to create room")
        }
    })

    function createRoom() {
        if (stompClientRef.current) { return }
        createRoomMutate()
    }

    function leaveRoom() {
        if (!stompClientRef.current || (!createdRoomId && !joinedRoomId)) { return }
        stompClientRef.current.deactivate()
        stompClientRef.current = null
    }

    function joinRoom(inputRoomId: string) {
        if (stompClientRef.current) { return }
        
        setIsJoinRoomOpen(false)
        joinRoomMutate(inputRoomId)
    }

    function onEditorChange(value : string|undefined) {
        setValue(value ?? "")

        if (!stompClientRef.current || (!createdRoomId && !joinedRoomId) || !editorRef.current) { return }
        if (debounceRef.current) { 
            clearTimeout(debounceRef.current)
            return 
        }

        const toSendRoomId = createdRoomId ? createdRoomId : joinedRoomId

        debounceRef.current = setTimeout(() => {
            if (!stompClientRef.current || (!createdRoomId && !joinedRoomId) || !editorRef.current) { return }
            console.log("Sending websocket update to server...")
            stompClientRef.current.publish({
                destination: `/app/collab/${toSendRoomId}`,
                body: JSON.stringify({
                    language: language,
                    version: LANGUAGE_VERSIONS[language],
                    files: [
                        {
                            content: editorRef.current.getValue()
                        }
                    ]
                })
            })
        }, 1000)
        
    }

    const connectedUsersList = connectedUsers.map(currentUser => {
        return (
            <div key={`connected-user-${currentUser}`} className="inline-block rounded-md">
                <IoMdPerson className="inline mr-1"/>
                <p className="inline">{currentUser}</p>
            </div>
        )
    })

    return (
        <>
            <ResponsiveDialog
                isOpen={isJoinRoomOpen}
                setIsOpen={setIsJoinRoomOpen}
                title="Join Room"
            >
                <JoinRoomForm handleFormSubmit={joinRoom} />
            </ResponsiveDialog>
            
            { stompClientRef.current ? <div className="flex flex-col gap-4 p-2 justify-center items-center font-semibold w-full">
                <div className="w-28 flex flex-col p-2 justify-center rounded-md items-center dark:bg-gray-800 shadow-md">
                    <h2>code:</h2>
                    <h3 className="text-lg">{createdRoomId ? createdRoomId : joinedRoomId ? joinedRoomId : ""}</h3>
                </div>
                <div className="flex w-full justify-center items-center gap-8 flex-wrap">
                    {connectedUsersList}
                </div>
            </div> : null}
            <div className="flex gap-4 w-full p-2 justify-between items-center overflow-x-auto">
                <div className="flex gap-2 items-center">
                    <DropdownMenu>
                        <DropdownMenuTrigger asChild>
                            <Button variant="outline" className="dark:bg-gray-800">
                                {LANGUAGE_ABBREVIATIONS[language]}
                                <span className="sr-only">Toggle theme</span>
                            </Button>
                        </DropdownMenuTrigger>
                        <DropdownMenuContent align="end">
                            {languagesDropdown}
                        </DropdownMenuContent>
                    </DropdownMenu>
                </div>
                <div className="flex gap-4">
                    <Button disabled={stompClientRef.current != null} onClick={createRoom} className="dark:bg-gray-800" variant="outline">Create Room</Button>
                    <Button disabled={stompClientRef.current != null} onClick={() => {setIsJoinRoomOpen(true)}} className="dark:bg-gray-800" variant="outline">Join Room</Button>
                    <Button disabled={stompClientRef.current == null} onClick={leaveRoom} className="dark:bg-gray-800" variant="outline">Leave Room</Button>

                    <Button disabled={false} onClick={handleUpload} className="dark:bg-gray-800" variant="outline">Upload to Cloud</Button>
                    <Button disabled={loading} onClick={handleExecute} className="dark:bg-gray-800" variant="outline">Run Code</Button>
                </div>
            </div>
            <div className="w-full h-screen flex flex-col md:flex-row gap-2 items-center">
                <div className="h-1/2 w-full md:w-1/2 md:h-full">
                    <Editor 
                        width="100%"
                        height="100%"
                        theme={`vs-${theme}`}
                        onMount={onMount}
                        language={language}
                        defaultValue={CODE_SNIPPETS[language]}
                        value={value}
                        onChange={onEditorChange}
                        options={{
                            contextmenu: false,
                            minimap: { enabled: false },
                            readOnly: false,
                            lineNumbers: "on",
                            scrollbar: {
                                vertical: "visible",
                                horizontal: "visible",
                            },
                            quickSuggestions: false,
                            suggestOnTriggerCharacters: false,
                            tabCompletion: "off",
                            wordBasedSuggestions: "off"
                        }}
                    />
                </div>
                <output className={outputClasses}>
                    <pre className={clsx(error && "text-red-400")}>
                        {outputBoxResult()}
                    </pre>
                </output>
            </div>
            <Toaster />
        </>
    )
}
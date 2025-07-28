"use client"

import Image from "next/image";
import { useQuery, useMutation } from '@tanstack/react-query'
import { useState } from "react"
import fileDownload from "js-file-download"
import clsx from "clsx"

import { Toaster } from "@/components/ui/sonner"
import { toast } from 'sonner'

export default function Home() {

  const [currentCursor, setCurrentCursor] = useState<string|null>()
  const [cursorStack, setCursorStack] = useState<string[]>([])

  const { data } = useQuery({
    queryKey: ["files", currentCursor],
    queryFn: async () => {
        const response = await fetch("http://localhost:8080/users/me/files", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
              token: currentCursor
            }),
            credentials: "include"
        })
        if (!response.ok) {
            const payload = await response.text()
            throw new Error(payload)
        }
        const json = await response.json()
        return json
    },
    placeholderData: (prev) => prev,
    refetchOnWindowFocus: false,
  })

  const {mutate:requestFileMutate} = useMutation({
    mutationFn: async ({fullPath, visualName}: {fullPath: string, visualName: string}) => {
      const response = await fetch("http://localhost:8080/users/me/file/request", {
        method: "POST",
        headers: {
          "Content-Type": "application/json"
        },
        body: JSON.stringify({path: fullPath}),
        credentials: "include"
      })
      if (!response.ok) {
          const payload = await response.text()
          throw new Error(payload)
      }
      const blob = await response.blob()
      fileDownload(blob, visualName)
    },
    onError: (e: any) => {
      toast.error(e?.message ?? "Unable to request file")
    }
  })

  const fileEntries = data && data.files ? Array.from({ length: data.files.length }, (_, i) => {

    const fullLink = i < data.files.length ? data.files[i].key : ""
    const visualLink = fullLink.split("/").slice(-1)[0]

    function relativeDownload() {
      if (fullLink === "" || visualLink === "") { return }
      console.log("Requesting", visualLink)
      requestFileMutate({fullPath: fullLink, visualName: visualLink})
    }

    const commonClasses = clsx("border-2", "border-black", "dark:border-gray-500", "py-2")

    return (
      <tr key={`cell-${i}`}>
        <td className={
            clsx(commonClasses, visualLink.length > 0 && "text-blue-400", visualLink.length > 0 && "font-semibold", visualLink.length > 0 && "cursor-pointer", visualLink.length > 0 && "underline")
          }
          >
            <a onClick={relativeDownload}>{visualLink}</a>
          </td>
        <td className={commonClasses}>{data.files[i].lastModified.split("T")[0]}</td>
      </tr>
    )
  }) : null

  function handlePreviousFilePage() {
    if (!data) { return }

    const prevStack = [...cursorStack]
    const prevCursor = prevStack.pop()

    console.log("Popping cursor from stack:", prevCursor)
    setCursorStack(prevStack)
    setCurrentCursor(prevCursor === "" ? null : prevCursor)

  }

  function handleNextFilePage() {
    if (!data) { return }
    console.log("adding token to cursor stack")
    const correctedCursor = currentCursor ?? ""
    setCursorStack((prev) => [...prev, correctedCursor])
    setCurrentCursor(data.nextToken)
  }

  console.log("cursor stack now is")
  console.log(cursorStack)
  if (data) {
    console.log("next token is: " + data.nextToken)
  }

  return (
    <main className="p-8 flex flex-col gap-8 font-sans">
      <h1 className="text-headers text-5xl font-black">Home</h1>
        <section>
            <h2 className="text-headers text-3xl font-bold mb-4">All Uploaded Files</h2>
            <div className="overflow-x-auto">
              <div className="max-h-[456px] overflow-y-auto">
                <table className="bg-gray-100 dark:bg-gray-800 w-full text-center min-w-[950px] table-fixed">
                  <thead>
                    <tr className="text-lg">
                      <th scope="col" className="w-3/5 py-2 border-2 border-black dark:border-gray-500">File Name</th>
                      <th scope="col" className="w-2/5 py-2 border-2 border-black dark:border-gray-500">Last Modified</th>
                    </tr>
                  </thead>
                  <tbody>
                    {fileEntries}
                  </tbody>
                </table>
                <div className="mt-16 flex justify-center items-center gap-2 font-black">
                  <button onClick={handlePreviousFilePage} className="bg-gray-200 dark:bg-gray-800 p-4 rounded-md w-1/5 cursor-pointer disabled:opacity-40" disabled={cursorStack.length === 0}>&lt;&lt;</button>
                  <button onClick={handleNextFilePage} className="bg-gray-200 dark:bg-gray-800 p-4 rounded-md w-1/5 cursor-pointer disabled:opacity-40" disabled={!data?.nextToken}>&gt;&gt;</button>
                </div>
              </div>
            </div>
        </section>
        <Toaster />
      </main>
  );
}
